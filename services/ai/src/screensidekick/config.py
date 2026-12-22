"""Application configuration managed via Pydantic Settings."""

from functools import lru_cache
from typing import Literal

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Central configuration for ScreenSidekick AI Service."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    app_name: str = "screensidekick"
    app_env: Literal["development", "testing", "production"] = "development"
    debug: bool = True
    host: str = "127.0.0.1"
    port: int = 8000
    api_v1_prefix: str = "/api/v1"
    log_level: str = "INFO"

    core_service_url: str = "http://localhost:8080"
    redis_url: str = "redis://localhost:6379/0"
    gemini_api_key: str = ""
    llm_model: str = "gemini-3.5-flash-lite"


@lru_cache
def get_settings() -> Settings:
    """Retrieve cached application settings instance."""
    return Settings()
