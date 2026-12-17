"""Internal agent chat route for Core BFF."""

import logging

from fastapi import APIRouter, Depends, Header

from screensidekick.agents.orchestrator import AgentOrchestrator
from screensidekick.agents.schemas import AgentChatRequest, AgentChatResponse
from screensidekick.config import Settings, get_settings

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/agent", tags=["Agent"])


def get_orchestrator(settings: Settings = Depends(get_settings)) -> AgentOrchestrator:
    """Provide an AgentOrchestrator configured from application settings."""
    return AgentOrchestrator(settings=settings)


@router.post(
    "/chat",
    response_model=AgentChatResponse,
    summary="Run Spoiler-Safe Agent Chat",
    description="Executes the LangGraph multi-agent pipeline with deterministic Spoiler Guard enforcement.",
)
async def agent_chat(
    request: AgentChatRequest,
    x_request_id: str | None = Header(default=None),
    orchestrator: AgentOrchestrator = Depends(get_orchestrator),
) -> AgentChatResponse:
    """Process a user query against their watchlist spoiler boundaries."""
    logger.info(
        "Processing agent chat request_id=%s user_id=%s conversation_id=%s boundaries=%d",
        x_request_id,
        request.user_id,
        request.conversation_id,
        len(request.spoiler_boundaries),
    )
    return await orchestrator.run(request)
