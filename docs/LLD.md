# Low-Level Design (LLD) – ScreenSidekick

## 1. Milestone 1: Backend Foundation

This document details the low-level technical design, class structures, design patterns, and contracts established in Milestone 1.

---

## 2. Package Architecture and Component Structure

ScreenSidekick uses the standard `src` layout to guarantee isolation between execution roots and library imports:

```text
src/screensidekick/
├── __init__.py           # Package versioning metadata
├── main.py               # Application factory & Lifespan management
├── config.py             # Strongly typed Pydantic Settings
└── api/
    ├── __init__.py
    └── routes/
        ├── __init__.py
        └── health.py     # System health and status endpoint
```

---

## 3. Design Patterns Applied

### 3.1 Application Factory Pattern (`create_app`)
- **Problem**: Directly instantiating `app = FastAPI(...)` at the module level makes integration testing rigid because runtime dependencies and configurations cannot easily be swapped per test execution.
- **Solution**: The `create_app(settings: Settings | None = None) -> FastAPI` factory allows unit and integration test harnesses to instantiate isolated application instances configured with mocked or isolated environment settings without mutating global application state.

```mermaid
classDiagram
    class Settings {
        +str app_name
        +str app_env
        +bool debug
        +str host
        +int port
        +str api_v1_prefix
        +str log_level
    }

    class HealthResponse {
        +str status
        +str application
    }

    class MainModule {
        +lifespan(app: FastAPI)
        +create_app(settings: Settings) FastAPI
    }

    class HealthRoute {
        +get_health(settings: Settings) HealthResponse
    }

    MainModule ..> Settings : creates/reads
    HealthRoute ..> HealthResponse : returns
    HealthRoute ..> Settings : injected via Depends
```

### 3.2 Dependency Injection Pattern (`Depends`)
- **Problem**: Direct calls to `os.environ` or global configuration objects throughout route handlers lead to tightly coupled code that is difficult to mock.
- **Solution**: Route handlers declare their configuration dependencies explicitly via FastAPI's `Depends(get_settings)`. During automated testing, `app.dependency_overrides[get_settings]` allows substituting test configurations seamlessly.

### 3.3 Singleton Configuration Pattern (`@lru_cache`)
- **Problem**: Reading environment variables and parsing `.env` files repeatedly on every incoming HTTP request introduces unnecessary file I/O and deserialization overhead.
- **Solution**: The `get_settings()` function uses Python's `@lru_cache` decorator. It evaluates once per process lifecycle and returns the cached `Settings` singleton on subsequent calls.

---

## 4. API Specification & Contracts

### 4.1 Health Check Endpoint

- **Route**: `GET /health` (also mounted at `GET /api/v1/health`)
- **Summary**: Health Check
- **Description**: Returns the system operational health and application name.
- **Query Parameters**: None
- **Request Body**: None

#### Success Response
- **HTTP Status**: `200 OK`
- **Content-Type**: `application/json`
- **Payload Schema**:
  ```json
  {
    "status": "healthy",
    "application": "screensidekick"
  }
  ```

#### Pydantic Model
```python
class HealthResponse(BaseModel):
    status: str
    application: str
```

---

## 5. Testing Strategy

1. **Isolation**: Tests instantiate isolated application instances using `create_app(settings=test_settings)`.
2. **Fast In-Memory Execution**: Tests use FastAPI's synchronous `TestClient` (backed by `httpx`) without spinning up network sockets or external ports.
3. **Assertions**:
   - HTTP status code equals `200`.
   - Response payload matches exact dictionary specification `{"status": "healthy", "application": "screensidekick"}`.
   - Both root `/health` and prefix-routed `/api/v1/health` routes are verified.

