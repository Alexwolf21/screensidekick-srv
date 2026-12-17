"""Pydantic contracts for the AI orchestrator service."""

from typing import Literal
from uuid import UUID

from pydantic import BaseModel, Field


class SpoilerBoundary(BaseModel):
    """Viewing progress boundary for a single movie or TV show."""

    media_item_id: UUID
    external_id: int
    media_type: Literal["MOVIE", "TV"]
    title: str
    status: Literal["PLANNED", "WATCHING", "COMPLETED", "DROPPED"]
    max_season: int = 0
    max_episode: int = 0
    completed: bool = False

    def allows_episode(self, season: int, episode: int) -> bool:
        """Return True if (season, episode) is within the user's watched progress."""
        if self.completed:
            return True
        if self.media_type == "MOVIE":
            return False
        if season < self.max_season:
            return True
        if season == self.max_season:
            return episode <= self.max_episode
        return False


class AgentChatRequest(BaseModel):
    """Incoming chat request from Core BFF."""

    user_id: UUID
    conversation_id: UUID
    query: str = Field(min_length=1)
    spoiler_boundaries: list[SpoilerBoundary] = Field(default_factory=list)


class ReferencedTitle(BaseModel):
    """Catalog title referenced by the AI response."""

    external_id: int
    media_type: Literal["MOVIE", "TV"]
    title: str
    rating: float | None = None


class AgentChatResponse(BaseModel):
    """Spoiler-checked response returned to Core BFF."""

    conversation_id: UUID
    answer: str
    intent: str
    referenced_titles: list[ReferencedTitle] = Field(default_factory=list)
    spoiler_filtered: bool = False
    warnings: list[str] = Field(default_factory=list)
