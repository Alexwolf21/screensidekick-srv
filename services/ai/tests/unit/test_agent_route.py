"""Unit tests for /api/v1/agent/chat route."""

from uuid import uuid4

from fastapi import status
from fastapi.testclient import TestClient

from screensidekick.agents.schemas import AgentChatResponse, ReferencedTitle
from screensidekick.api.routes.agent import get_orchestrator
from screensidekick.config import Settings
from screensidekick.main import create_app


class StubOrchestrator:
    """Stub orchestrator avoiding external network calls during unit tests."""

    async def run(self, request) -> AgentChatResponse:
        return AgentChatResponse(
            conversation_id=request.conversation_id,
            answer="Consider Better Call Saul (TV, rating 8.70).",
            intent="RECOMMENDATION",
            referenced_titles=[
                ReferencedTitle(external_id=60059, media_type="TV", title="Better Call Saul", rating=8.7)
            ],
            spoiler_filtered=False,
            warnings=[],
        )


def test_agent_chat_returns_200_and_structured_payload() -> None:
    app = create_app(settings=Settings(app_env="testing", debug=True))
    app.dependency_overrides[get_orchestrator] = lambda: StubOrchestrator()

    payload = {
        "user_id": str(uuid4()),
        "conversation_id": str(uuid4()),
        "query": "Recommend something like Breaking Bad",
        "spoiler_boundaries": [],
    }

    with TestClient(app) as client:
        response = client.post("/api/v1/agent/chat", json=payload, headers={"X-Request-ID": "req-123"})

    assert response.status_code == status.HTTP_200_OK
    data = response.json()
    assert data["intent"] == "RECOMMENDATION"
    assert data["spoiler_filtered"] is False
    assert data["referenced_titles"][0]["title"] == "Better Call Saul"
