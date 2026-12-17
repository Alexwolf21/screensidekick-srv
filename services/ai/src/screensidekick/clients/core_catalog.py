"""Async HTTP client for querying the Core Service catalogue."""

import logging
from typing import Any

import httpx

logger = logging.getLogger(__name__)


class CoreCatalogClient:
    """Queries Core Service's catalogue endpoints for grounded title metadata."""

    def __init__(self, base_url: str, timeout_seconds: float = 5.0) -> None:
        self._base_url = base_url.rstrip("/")
        self._timeout = timeout_seconds

    async def search(self, query: str, media_type: str | None = None) -> list[dict[str, Any]]:
        """Search titles in Core Service."""
        params: dict[str, str] = {"query": query}
        if media_type:
            params["type"] = media_type

        try:
            async with httpx.AsyncClient(base_url=self._base_url, timeout=self._timeout) as client:
                response = await client.get("/api/v1/catalog/search", params=params)
                response.raise_for_status()
                data = response.json()
                return data if isinstance(data, list) else []
        except httpx.HTTPError as exc:
            logger.warning("Core catalog search failed for query=%r: %s", query, exc)
            return []

    async def get_details(self, media_type: str, external_id: int) -> dict[str, Any] | None:
        """Fetch title details from Core Service."""
        try:
            async with httpx.AsyncClient(base_url=self._base_url, timeout=self._timeout) as client:
                response = await client.get(f"/api/v1/catalog/{media_type}/{external_id}")
                response.raise_for_status()
                return response.json()
        except httpx.HTTPError as exc:
            logger.warning("Core catalog detail lookup failed for %s/%s: %s", media_type, external_id, exc)
            return None
