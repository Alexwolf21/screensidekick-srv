# High-Level Design (HLD) – ScreenSidekick

## 1. System Overview

**ScreenSidekick** is a personal AI entertainment companion for movies and television shows. It provides users with catalog exploration, watchlist management, viewing progress tracking, and intelligent multi-agent conversational assistance with deterministic spoiler protection.

---

## 2. Architectural Paradigm: Modular Monolith

ScreenSidekick is designed as a **Modular Monolith**. Rather than introducing distributed microservices prematurely, the application enforces strict module boundaries within a single deployable unit.

### Why Modular Monolith?
- **High Cohesion, Low Coupling**: Modules interact via explicit interfaces, preventing spaghetti code while avoiding network latency and distributed transaction complexities.
- **Developer Velocity**: Rapid development, single code repository, straightforward debugging, and simple integration testing.
- **Future Extraction**: When scaling requirements dictate (e.g., isolating heavy LLM agent workflows or real-time progress syncing), individual modules can be extracted into microservices with minimal refactoring.

```mermaid
flowchart TD
    User["User Client (Browser)"] -->|HTTPS / REST| Frontend["React + TypeScript Frontend"]
    Frontend -->|REST APIs / WebSockets| APIGateway["FastAPI API Layer"]

    subgraph Backend_Modular_Monolith ["FastAPI Modular Monolith"]
        APIGateway --> CatalogModule["Catalogue Module"]
        APIGateway --> WatchlistModule["Watchlist & Progress Module"]
        APIGateway --> AIModule["Agentic AI Orchestrator"]

        AIModule --> LangGraphEngine["LangGraph State Engine"]
        LangGraphEngine --> SupervisorAgent["Supervisor Agent"]
        SupervisorAgent --> ResearchAgent["Research Agent"]
        SupervisorAgent --> RecoAgent["Recommendation Agent"]
        SupervisorAgent --> SpoilerGuard["Spoiler Guard (Deterministic + LLM)"]
    end

    CatalogModule --> TMDB["TMDB / External Metadata API"]
    AIModule --> CloudLLM["Cloud LLM API (OpenAI)"]
    WatchlistModule --> Postgres[("PostgreSQL")]
    AIModule --> Redis[("Redis (Cache & State)")]
```

---

## 3. Core Subsystems and Responsibilities

### 3.1 REST API Layer (FastAPI)
- Exposes versioned HTTP endpoints (`/health`, `/api/v1/...`).
- Validates incoming request payloads using Pydantic.
- Handles authentication, request tracing, and exception translation to HTTP status codes.

### 3.2 Catalogue Subsystem
- Integrates with TMDB and other metadata providers through an **Adapter Pattern**.
- Caches frequently accessed titles in Redis to minimize third-party API rate limits.
- Exposes search, filtering, and detail retrieval capabilities.

### 3.3 Watchlist and Progress Subsystem
- Manages user watchlists with lifecycle statuses: `PLANNED`, `WATCHING`, `COMPLETED`.
- Tracks granular progress down to season and episode indices.
- Exposes progress state used directly by the Spoiler Guard to protect the user from narrative spoilers.

### 3.4 Agentic AI Subsystem (LangGraph)
- **Supervisor Agent**: Parses user queries, identifies intent, retrieves user watch history, and routes tasks to specialized agents.
- **Research Agent**: Fetches up-to-date metadata, trivia, cast info, and contextual show details via tools.
- **Recommendation Agent**: Implements recommendation strategies (genre-based, collaborative, similarity-based).
- **Spoiler Guard**: Evaluates generated content against the user's current episode progress. Unlike purely prompt-based moderation, it applies deterministic rules first, using LLM verification only as an auxiliary layer.

---

## 4. Data Flow: Example Recommendation Request

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant FE as React Frontend
    participant API as FastAPI Backend
    participant LG as LangGraph Supervisor
    participant DB as PostgreSQL
    participant RA as Research Agent
    participant SG as Spoiler Guard

    User->>FE: "Recommend something like Breaking Bad, no spoilers"
    FE->>API: POST /api/v1/chat/completions
    API->>LG: Initialize AgentState(query, user_id)
    LG->>DB: Query User Watch Progress & Preferences
    DB-->>LG: Watchlist: Breaking Bad (Completed), Better Call Saul (S2E3)
    LG->>RA: Research titles similar to Breaking Bad
    RA-->>LG: Candidate titles (Better Call Saul, Ozark, The Wire)
    LG->>SG: Validate recommendations against S2E3 progress
    SG-->>LG: Approved response (Spoiler-safe for S2E3)
    LG-->>API: Formatted response payload
    API-->>FE: HTTP 200 JSON Response
    FE-->>User: Render recommendation cards
```

---

## 5. Technology Choices and Justifications

| Component | Choice | Justification |
| :--- | :--- | :--- |
| **Language** | Python 3.12+ | Rich ecosystem for both async backend services and modern AI/LLM tooling. |
| **Package Manager** | `uv` (Astral) | 10-100x faster than pip/poetry, unified virtualenv, locking, and execution tooling. |
| **Web Framework** | FastAPI | High performance async ASGI framework with native Pydantic validation and auto OpenAPI specs. |
| **Agent Orchestration** | LangGraph | Deterministic graph-based state machine; enables cyclic flows, conditional routing, and short/long-term memory. |
| **Primary Database** | PostgreSQL 16 | ACID-compliant relational storage for watchlists, user accounts, and structured media items. |
| **Cache & Queue** | Redis | Fast in-memory key-value store for session caching, rate-limiting, and background agent state caching. |
| **Linter / Formatter** | Ruff | Rust-based unified linter and formatter, replacing flake8, black, and isort with zero-config speed. |

---

## 6. Milestone 1 Implementation Scope

The initial scope (Milestone 1, Task 001) implements the foundational backend skeleton:
- Package initialization under `src/screensidekick/` using the `src` layout.
- Application factory and ASGI lifespan management in `main.py`.
- Strongly typed settings management via `pydantic-settings` in `config.py`.
- Health check endpoint (`GET /health` and `GET /api/v1/health`).
- Test suite with Pytest and FastAPI `TestClient`.
- Code quality configuration with Ruff.

