"""Unit tests for deterministic SpoilerGuard enforcement."""

from uuid import uuid4

from screensidekick.agents.schemas import SpoilerBoundary
from screensidekick.agents.spoiler_guard import SpoilerGuard


def test_spoiler_guard_redacts_unwatched_episode() -> None:
    guard = SpoilerGuard()
    boundary = SpoilerBoundary(
        media_item_id=uuid4(),
        external_id=60059,
        media_type="TV",
        title="Better Call Saul",
        status="WATCHING",
        max_season=2,
        max_episode=3,
        completed=False,
    )
    draft = (
        "Better Call Saul S2E2 is a great setup. "
        "In Better Call Saul S3E5, Chuck's scheme completely backfires!"
    )

    sanitized, filtered, warnings = guard.validate_and_sanitize(draft, [boundary])

    assert filtered is True
    assert "Better Call Saul S2E2 is a great setup." in sanitized
    assert "Chuck's scheme" not in sanitized
    assert "[Spoiler hidden for Better Call Saul beyond S2E3.]" in sanitized
    assert len(warnings) == 1


def test_spoiler_guard_allows_completed_show() -> None:
    guard = SpoilerGuard()
    boundary = SpoilerBoundary(
        media_item_id=uuid4(),
        external_id=1396,
        media_type="TV",
        title="Breaking Bad",
        status="COMPLETED",
        max_season=5,
        max_episode=16,
        completed=True,
    )
    draft = "Breaking Bad S5E16 ties up every storyline."

    sanitized, filtered, warnings = guard.validate_and_sanitize(draft, [boundary])

    assert filtered is False
    assert sanitized == draft
    assert warnings == []
