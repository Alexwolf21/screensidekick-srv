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
flowchart LR
    User(["User"]) --> Web["React Web App (web/)"]
    Web -->|REST / JWT| Core

    subgraph Core ["Core Service — Spring Boot (services/core)"]
        direction TB
        Auth["Auth & Profiles"]
        Catalog["Catalogue"]
        Watchlist["Watchlist & Progress"]
        ChatBFF["Chat BFF"]
    end

    subgraph AI ["AI Service — FastAPI + LangGraph (services/ai)"]
        direction TB
        Supervisor["Supervisor Agent"]
        Workers["Research & Reco Agents"]
        Teaser["Teaser Resolver (E+1)"]
        Guard["Spoiler Guard (Strict / Teaser)"]
        Supervisor --> Workers --> Teaser --> Guard
    end

    ChatBFF -->|"Internal HTTP + X-Internal-API-Key"| AI
    Core --> Postgres[("PostgreSQL 16")]
    Core --> Redis[("Redis (Catalogue Cache)")]
    AI --> RedisAI[("Redis (LangGraph Memory)")]
    Catalog --> Provider(["Metadata Provider"])
    AI --> LLM(["Google Gemini"])
```

---

## 3. Core Subsystems and Responsibilities

### 3.1 REST API Layer (FastAPI)
- Exposes versioned HTTP endpoints (`/health`, `/api/v1/...`).
- Validates incoming request payloads using Pydantic.
- Handles authentication, request tracing, and exception translation to HTTP status codes.

### 3.2 Catalogue Subsystem
- Integrates with external or mock metadata providers through an **Adapter Pattern** (`MetadataProvider`).
- Caches frequently accessed titles in Redis for low-latency lookups.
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

## 4. Data Flow: Teaser Mode & Spoiler-Safe Chat

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Web as React Frontend
    participant Core as Core Service (Spring Boot)
    participant DB as PostgreSQL
    participant AI as AI Service (FastAPI + LangGraph)
    participant Redis as Redis Memory
    participant Gemini as Google Gemini

    User->>Web: "Give me a hint for the next Peaky Blinders episode!"
    Web->>Core: POST /api/v1/chat (JWT, spoilerMode=TEASER)
    Core->>DB: Load Watchlist Boundaries & User Preferences
    DB-->>Core: Peaky Blinders (S2E2), default_mode=TEASER
    Core->>AI: POST /api/v1/agent/chat (X-Internal-API-Key, spoiler_boundaries, spoiler_mode=TEASER)
    AI->>Redis: Load prior conversation turns (conversation_id)
    Redis-->>AI: Previous turns
    AI->>AI: SupervisorAgent classifies intent -> RESEARCH
    AI->>Core: GET /api/v1/catalog/tv/{id}/seasons/2 (fetch E+1 = S2E3 only)
    Core-->>AI: S2E3 title & overview (E+2+ never fetched)
    AI->>Gemini: Generate witty 1-2 sentence teaser for S2E3 (no twists)
    Gemini-->>AI: Draft teaser
    AI->>AI: SpoilerGuard validates S2E3 allowed, S2E4+/S3+ blocked (retry up to 2x if needed)
    AI->>Redis: Save conversation turn
    AI-->>Core: Verified ChatResponse
    Core-->>Web: HTTP 200 JSON Response
    Web-->>User: Render playful next-episode teaser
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

