"""Unit tests for the health check endpoint."""

import pytest
from fastapi import status
from fastapi.testclient import TestClient

from screensidekick.config import Settings, get_settings
from screensidekick.main import create_app


@pytest.fixture
def test_settings() -> Settings:
    """Fixture providing isolated test settings."""
    return Settings(
        app_name="screensidekick",
        app_env="testing",
        debug=True,
    )


@pytest.fixture
def client(test_settings: Settings) -> TestClient:
    """Fixture providing a TestClient configured with test settings."""
    app = create_app(settings=test_settings)
    app.dependency_overrides[get_settings] = lambda: test_settings
    with TestClient(app) as test_client:
        yield test_client


def test_health_check_returns_200_and_expected_payload(client: TestClient) -> None:
    """Verify that GET /health returns 200 with valid status and application name."""
    response = client.get("/health")

    assert response.status_code == status.HTTP_200_OK
    data = response.json()
    assert data == {
        "status": "healthy",
        "application": "screensidekick",
    }


def test_health_check_versioned_endpoint(client: TestClient) -> None:
    """Verify that GET /api/v1/health is also accessible and returns identical payload."""
    response = client.get("/api/v1/health")

    assert response.status_code == status.HTTP_200_OK
    data = response.json()
    assert data["status"] == "healthy"
    assert data["application"] == "screensidekick"

