"""Deterministic-first Spoiler Guard for enforcing user viewing boundaries."""

import re

from screensidekick.agents.schemas import SpoilerBoundary

# Matches S2E4, S02E04, Season 2 Episode 4, or Season 2
_EPISODE_PATTERN = re.compile(
    r"\b(?:S(?P<s1>\d{1,2})\s*E(?P<e1>\d{1,3})|Season\s+(?P<s2>\d{1,2})(?:\s*(?:,?\s*Episode|Ep\.?)\s*(?P<e2>\d{1,3}))?)\b",
    re.IGNORECASE,
)


class SpoilerGuard:
    """Validates draft responses against exact user viewing progress."""

    def validate_and_sanitize(
        self,
        draft_response: str,
        boundaries: list[SpoilerBoundary],
    ) -> tuple[str, bool, list[str]]:
        """Check for episode/season spoilers and redact unsafe sentences.

        Returns (sanitized_text, spoiler_filtered, warnings).
        """
        if not draft_response or not boundaries:
            return draft_response, False, []

        active_boundaries = [b for b in boundaries if not b.completed]
        if not active_boundaries:
            return draft_response, False, []

        sentences = re.split(r"(?<=[.!?])\s+", draft_response)
        sanitized_sentences: list[str] = []
        warnings: list[str] = []
        filtered = False

        for sentence in sentences:
            violated = self._find_violated_boundary(sentence, active_boundaries)
            if violated is not None:
                filtered = True
                limit_label = (
                    f"S{violated.max_season}E{violated.max_episode}"
                    if violated.media_type == "TV"
                    else "not yet completed"
                )
                warnings.append(
                    f"Filtered potential spoiler for '{violated.title}' (your progress: {limit_label})."
                )
                sanitized_sentences.append(
                    f"[Spoiler hidden for {violated.title} beyond {limit_label}.]"
                )
            else:
                sanitized_sentences.append(sentence)

        return " ".join(sanitized_sentences), filtered, warnings

    def _find_violated_boundary(
        self,
        sentence: str,
        boundaries: list[SpoilerBoundary],
    ) -> SpoilerBoundary | None:
        sentence_lower = sentence.lower()
        mentioned = [b for b in boundaries if b.title.lower() in sentence_lower]
        if not mentioned:
            return None

        matches = list(_EPISODE_PATTERN.finditer(sentence))
        if not matches:
            return None

        for boundary in mentioned:
            if boundary.media_type != "TV":
                continue
            for match in matches:
                season = int(match.group("s1") or match.group("s2"))
                ep_raw = match.group("e1") or match.group("e2")
                episode = int(ep_raw) if ep_raw is not None else 1
                if not boundary.allows_episode(season, episode):
                    return boundary

        return None
