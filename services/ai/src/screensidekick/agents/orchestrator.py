"""LangGraph multi-agent orchestrator for ScreenSidekick AI."""

import logging
from typing import Any, Literal, TypedDict

from langgraph.graph import END, START, StateGraph

from screensidekick.agents.schemas import (
    AgentChatRequest,
    AgentChatResponse,
    ReferencedTitle,
    SpoilerBoundary,
)
from screensidekick.agents.spoiler_guard import SpoilerGuard
from screensidekick.clients.core_catalog import CoreCatalogClient
from screensidekick.config import Settings

logger = logging.getLogger(__name__)

_RECOMMENDATION_KEYWORDS = ("recommend", "similar", "like ", "suggest", "what should i watch", "next")


class AgentState(TypedDict, total=False):
    """Shared state passed across LangGraph nodes."""

    user_id: str
    conversation_id: str
    query: str
    intent: Literal["RECOMMENDATION", "RESEARCH"]
    spoiler_boundaries: list[SpoilerBoundary]
    candidate_titles: list[dict[str, Any]]
    draft_response: str
    final_response: str
    spoiler_filtered: bool
    warnings: list[str]


class AgentOrchestrator:
    """Coordinates Supervisor, Research, Recommendation, and Spoiler Guard nodes."""

    def __init__(self, settings: Settings, catalog_client: CoreCatalogClient | None = None) -> None:
        self._settings = settings
        self._catalog = catalog_client or CoreCatalogClient(settings.core_service_url)
        self._spoiler_guard = SpoilerGuard()
        self._graph = self._build_graph()

    def _build_graph(self):
        graph = StateGraph(AgentState)
        graph.add_node("supervisor", self._supervisor_node)
        graph.add_node("research", self._research_node)
        graph.add_node("recommendation", self._recommendation_node)
        graph.add_node("spoiler_guard", self._spoiler_guard_node)

        graph.add_edge(START, "supervisor")
        graph.add_conditional_edges(
            "supervisor",
            self._route_by_intent,
            {
                "RECOMMENDATION": "recommendation",
                "RESEARCH": "research",
            },
        )
        graph.add_edge("recommendation", "spoiler_guard")
        graph.add_edge("research", "spoiler_guard")
        graph.add_edge("spoiler_guard", END)
        return graph.compile()

    async def run(self, request: AgentChatRequest) -> AgentChatResponse:
        """Execute the LangGraph pipeline for a user query."""
        initial_state: AgentState = {
            "user_id": str(request.user_id),
            "conversation_id": str(request.conversation_id),
            "query": request.query,
            "spoiler_boundaries": request.spoiler_boundaries,
            "candidate_titles": [],
            "warnings": [],
        }
        result = await self._graph.ainvoke(initial_state)

        referenced = [
            ReferencedTitle(
                external_id=item["externalId"],
                media_type=item["mediaType"],
                title=item["title"],
                rating=item.get("rating"),
            )
            for item in result.get("candidate_titles", [])
            if "externalId" in item and "mediaType" in item and "title" in item
        ]

        return AgentChatResponse(
            conversation_id=request.conversation_id,
            answer=result.get("final_response", ""),
            intent=result.get("intent", "RESEARCH"),
            referenced_titles=referenced,
            spoiler_filtered=result.get("spoiler_filtered", False),
            warnings=result.get("warnings", []),
        )

    async def _supervisor_node(self, state: AgentState) -> dict[str, Any]:
        query_lower = state["query"].lower()
        intent: Literal["RECOMMENDATION", "RESEARCH"] = (
            "RECOMMENDATION"
            if any(kw in query_lower for kw in _RECOMMENDATION_KEYWORDS)
            else "RESEARCH"
        )
        return {"intent": intent}

    def _route_by_intent(self, state: AgentState) -> str:
        return state.get("intent", "RESEARCH")

    async def _research_node(self, state: AgentState) -> dict[str, Any]:
        candidates = await self._find_relevant_titles(state["query"], state.get("spoiler_boundaries", []))
        draft = await self._generate_text(
            intent="RESEARCH",
            query=state["query"],
            candidates=candidates,
            boundaries=state.get("spoiler_boundaries", []),
        )
        return {"candidate_titles": candidates, "draft_response": draft}

    async def _recommendation_node(self, state: AgentState) -> dict[str, Any]:
        candidates = await self._find_relevant_titles(state["query"], state.get("spoiler_boundaries", []))
        if not candidates:
            # Fallback broad queries against Core catalog if specific query had no direct hit
            for fallback_term in ("Drama", "Sci-Fi", "Crime"):
                candidates = await self._catalog.search(fallback_term)
                if candidates:
                    break

        draft = await self._generate_text(
            intent="RECOMMENDATION",
            query=state["query"],
            candidates=candidates,
            boundaries=state.get("spoiler_boundaries", []),
        )
        return {"candidate_titles": candidates, "draft_response": draft}

    async def _spoiler_guard_node(self, state: AgentState) -> dict[str, Any]:
        sanitized, filtered, warnings = self._spoiler_guard.validate_and_sanitize(
            state.get("draft_response", ""),
            state.get("spoiler_boundaries", []),
        )
        return {
            "final_response": sanitized,
            "spoiler_filtered": filtered,
            "warnings": warnings,
        }

    async def _find_relevant_titles(
        self,
        query: str,
        boundaries: list[SpoilerBoundary],
    ) -> list[dict[str, Any]]:
        results = await self._catalog.search(query)
        if results:
            return results[:5]

        # Try matching any title from the user's watchlist mentioned in the query
        query_lower = query.lower()
        for boundary in boundaries:
            if boundary.title.lower() in query_lower:
                matched = await self._catalog.search(boundary.title)
                if matched:
                    return matched[:5]
        return []

    async def _generate_text(
        self,
        intent: str,
        query: str,
        candidates: list[dict[str, Any]],
        boundaries: list[SpoilerBoundary],
    ) -> str:
        if self._settings.gemini_api_key:
            llm_answer = await self._call_llm(intent, query, candidates, boundaries)
            if llm_answer:
                return llm_answer

        return self._build_grounded_fallback(intent, query, candidates, boundaries)

    async def _call_llm(
        self,
        intent: str,
        query: str,
        candidates: list[dict[str, Any]],
        boundaries: list[SpoilerBoundary],
    ) -> str | None:
        try:
            from langchain_core.messages import HumanMessage, SystemMessage
            from langchain_google_genai import ChatGoogleGenerativeAI

            boundary_lines = [
                f"- {b.title} ({b.media_type}): status={b.status}"
                + (f", watched up to S{b.max_season}E{b.max_episode}" if b.media_type == "TV" and not b.completed else "")
                for b in boundaries
            ]
            catalog_lines = [
                f"- {c.get('title')} ({c.get('mediaType')}, rating={c.get('rating')}): {c.get('overview', '')}"
                for c in candidates
            ]

            system_prompt = (
                "You are ScreenSidekick, a spoiler-aware entertainment companion. "
                "NEVER reveal plot events beyond the user's watched episode boundaries.\n"
                f"Intent: {intent}\n"
                "User Watchlist Boundaries:\n"
                + ("\n".join(boundary_lines) if boundary_lines else "- None")
                + "\nCatalog Context:\n"
                + ("\n".join(catalog_lines) if catalog_lines else "- No exact catalog matches")
            )

            llm = ChatGoogleGenerativeAI(
                model=self._settings.llm_model,
                google_api_key=self._settings.gemini_api_key,
                temperature=0.4,
                max_retries=2,
            )
            response = await llm.ainvoke([
                SystemMessage(content=system_prompt),
                HumanMessage(content=query),
            ])
            return str(response.content)
        except Exception as exc:
            logger.warning("LLM call failed, falling back to grounded template: %s", exc)
            return None

    def _build_grounded_fallback(
        self,
        intent: str,
        query: str,
        candidates: list[dict[str, Any]],
        boundaries: list[SpoilerBoundary],
    ) -> str:
        progress_note = ""
        if boundaries:
            tracked = ", ".join(
                f"{b.title} (S{b.max_season}E{b.max_episode})" if b.media_type == "TV" and not b.completed else f"{b.title} ({b.status})"
                for b in boundaries[:5]
            )
            progress_note = f" Respecting your current progress ({tracked}),"

        if not candidates:
            return (
                f"I checked the catalogue for '{query}',{progress_note} but couldn't find a direct match. "
                "Try searching by title or genre (for example: Breaking Bad, Dark, Inception, or Sci-Fi)."
            )

        titles_summary = "; ".join(
            f"{c.get('title')} ({c.get('mediaType')}, rating {c.get('rating')})"
            for c in candidates[:3]
        )
        if intent == "RECOMMENDATION":
            return (
                f"Here are spoiler-safe picks based on our catalogue:{progress_note} "
                f"consider {titles_summary}."
            )
        top = candidates[0]
        return (
            f"{top.get('title')} ({top.get('mediaType')}): {top.get('overview', '')} "
            f"(Catalogue rating: {top.get('rating')})."
        )
