"""Application configuration managed via Pydantic Settings."""

from functools import lru_cache
from typing import Literal

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Central configuration for ScreenSidekick.

    Values are loaded with the following precedence:
    1. Environment variables
    2. .env file
    3. Default values defined here
    """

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


@lru_cache
def get_settings() -> Settings:
    """Retrieve cached application settings instance.

    Uses lru_cache to ensure settings are parsed once per process lifecycle,
    preventing repeated disk I/O on every request or dependency lookup.
    """
    return Settings()

