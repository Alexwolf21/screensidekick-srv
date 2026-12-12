"""Health check route definitions."""

from fastapi import APIRouter, Depends
from pydantic import BaseModel

from screensidekick.config import Settings, get_settings

router = APIRouter(tags=["Health"])


class HealthResponse(BaseModel):
    """Schema representing the health check response payload."""

    status: str
    application: str


@router.get(
    "/health",
    response_model=HealthResponse,
    summary="Health Check",
    description="Returns the operational status and application name.",
)
async def get_health(settings: Settings = Depends(get_settings)) -> HealthResponse:
    """Return system operational status and application metadata."""
    return HealthResponse(
        status="healthy",
        application=settings.app_name,
    )

