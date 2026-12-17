"""FastAPI application entrypoint for ScreenSidekick."""

import logging
from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager

from fastapi import FastAPI

from screensidekick.api.routes import agent, health
from screensidekick.config import Settings, get_settings


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    """Manage application startup and shutdown lifecycle.

    Replaces legacy on_event('startup') and on_event('shutdown') hooks
    with standard Python asynchronous context management.
    """
    settings = get_settings()
    logging.basicConfig(
        level=getattr(logging, settings.log_level.upper(), logging.INFO),
        format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
    )
    logger = logging.getLogger("screensidekick")
    logger.info("Starting %s in %s mode", settings.app_name, settings.app_env)

    yield

    logger.info("Shutting down %s", settings.app_name)


def create_app(settings: Settings | None = None) -> FastAPI:
    """Application factory for ScreenSidekick.

    Using the factory pattern facilitates testing by allowing custom
    or mocked configuration instances to be passed into fresh app instances.
    """
    if settings is None:
        settings = get_settings()

    application = FastAPI(
        title="ScreenSidekick API",
        description="AI-Powered Entertainment Companion for movies and TV shows.",
        version="0.1.0",
        docs_url="/docs" if settings.debug else None,
        redoc_url="/redoc" if settings.debug else None,
        lifespan=lifespan,
    )

    # Register root routes
    application.include_router(health.router)

    # Also register routes under API prefix (e.g., /api/v1) for versioning
    application.include_router(health.router, prefix=settings.api_v1_prefix)
    application.include_router(agent.router, prefix=settings.api_v1_prefix)

    return application


# Global ASGI application instance for uvicorn / fastapi dev runner
app = create_app()

