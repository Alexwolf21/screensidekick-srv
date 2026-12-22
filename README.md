# ScreenSidekick

ScreenSidekick is a personal AI entertainment companion for movies and television shows. It helps users discover content, track watch progress, maintain a watchlist, and interact with specialized AI agents with deterministic spoiler protection.

## Core Features
- **Movie & TV Catalogue**: Search and explore rich metadata via a pluggable Metadata Provider.
- **Watchlist & Progress Tracking**: Categorize titles (Planned, Watching, Completed) and track season/episode progress.
- **Spoiler Guard**: Enforce deterministic spoiler boundaries based on user viewing progress before delivering responses.
- **Multi-Agent Orchestrator**: LangGraph-coordinated supervisor, research, and recommendation agents.
- **Context & Memory**: Short-term conversational context and long-term user preferences.

---

## Architecture Overview

ScreenSidekick follows a **Polyglot Microservices** architecture in a unified **Monorepo**:
- **Web Frontend (`web/`)**: React + TypeScript frontend (Vite).
- **Core Service (`services/core/`)**: Java 21 + Spring Boot 3.x (Auth, Movie/TV Catalogue, Watchlist & Progress, PostgreSQL, Redis, API Gateway/BFF).
- **AI Service (`services/ai/`)**: Python 3.12+ + FastAPI + LangGraph (Supervisor, Research, Recommendation, and Spoiler Guard agents, Redis checkpointing).
- **Persistence**: PostgreSQL (owned by `core`) & Redis (Catalogue cache and LangGraph state).

### System Architecture (HLD)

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

### Database Schema (ERD)

```mermaid
erDiagram
    users {
        uuid id PK
        varchar email UK
        varchar username UK
        varchar password_hash
        jsonb preferences
        timestamptz created_at
        timestamptz updated_at
    }

    media_items {
        uuid id PK
        int external_id "UK with media_type"
        varchar media_type "MOVIE or TV"
        varchar title
        text overview
        date release_date
        jsonb genres
        varchar poster_path
        decimal rating
        int total_seasons "null for MOVIE"
        timestamptz last_synced_at
    }

    tv_seasons {
        uuid id PK
        uuid media_item_id FK
        int season_number "UK with media_item_id"
        int episode_count
    }

    episodes {
        uuid id PK
        uuid season_id FK
        int episode_number "UK with season_id"
        varchar title
        text overview
        date air_date
    }

    watchlist_entries {
        uuid id PK
        uuid user_id FK
        uuid media_item_id FK "UK with user_id"
        varchar status "PLANNED, WATCHING, COMPLETED, DROPPED"
        int current_season
        int current_episode
        decimal user_rating
        text notes
        timestamptz created_at
        timestamptz updated_at
    }

    conversation_sessions {
        uuid id PK
        uuid user_id FK
        varchar title
        timestamptz created_at
        timestamptz last_message_at
    }

    users ||--o{ watchlist_entries : "owns"
    media_items ||--o{ watchlist_entries : "tracked in"
    media_items ||--o{ tv_seasons : "has"
    tv_seasons ||--o{ episodes : "contains"
    users ||--o{ conversation_sessions : "starts"
```

### Class Diagrams

#### Catalogue, Watchlist & Persistence Layer
```mermaid
classDiagram
    class MediaType {
        <<enumeration>>
        MOVIE
        TV
    }

    class WatchStatus {
        <<enumeration>>
        PLANNED
        WATCHING
        COMPLETED
        DROPPED
    }

    class MediaItem {
        +UUID id
        +int external_id
        +MediaType media_type
        +str title
        +str overview
        +date release_date
        +list~str~ genres
        +float rating
        +str poster_path
    }

    class TVSeason {
        +int season_number
        +int episode_count
        +list~Episode~ episodes
    }

    class Episode {
        +int season_number
        +int episode_number
        +str title
        +str overview
        +date air_date
    }

    class User {
        +UUID id
        +str email
        +str username
        +dict preferences
        +datetime created_at
    }

    class WatchlistEntry {
        +UUID id
        +UUID user_id
        +UUID media_id
        +WatchStatus status
        +int current_season
        +int current_episode
        +float user_rating
        +datetime updated_at
        +advance_progress(season: int, episode: int) void
        +mark_completed() void
    }

    class MetadataProvider {
        <<interface>>
        +search(query: str, media_type: MediaType) list~MediaItem~
        +get_details(external_id: int, media_type: MediaType) MediaItem
        +get_season(external_id: int, season_number: int) TVSeason
    }

    class MockMetadataProvider {
        +search(query: str, media_type: MediaType) list~MediaItem~
        +get_details(external_id: int, media_type: MediaType) MediaItem
        +get_season(external_id: int, season_number: int) TVSeason
    }

    class CacheBackend {
        <<interface>>
        +get(key: str) Any
        +set(key: str, value: Any, ttl_seconds: int) void
        +delete(key: str) void
    }

    class RedisCache {
        -Redis client
        +get(key: str) Any
        +set(key: str, value: Any, ttl_seconds: int) void
        +delete(key: str) void
    }

    class WatchlistRepository {
        <<interface>>
        +get_by_user(user_id: UUID) list~WatchlistEntry~
        +get_entry(user_id: UUID, media_id: UUID) WatchlistEntry
        +upsert(entry: WatchlistEntry) WatchlistEntry
        +delete(entry_id: UUID) void
    }

    class SQLAlchemyWatchlistRepo {
        -AsyncSession session
        +get_by_user(user_id: UUID) list~WatchlistEntry~
        +get_entry(user_id: UUID, media_id: UUID) WatchlistEntry
        +upsert(entry: WatchlistEntry) WatchlistEntry
        +delete(entry_id: UUID) void
    }

    class CatalogService {
        -MetadataProvider provider
        -CacheBackend cache
        +search_titles(query: str) list~MediaItem~
        +get_title_details(external_id: int, media_type: MediaType) MediaItem
    }

    class WatchlistService {
        -WatchlistRepository repo
        -CatalogService catalog
        +add_to_watchlist(user_id: UUID, external_id: int, status: WatchStatus) WatchlistEntry
        +update_progress(user_id: UUID, media_id: UUID, season: int, episode: int) WatchlistEntry
        +get_spoiler_boundaries(user_id: UUID) list~SpoilerBoundary~
    }

    MediaItem "1" *-- "0..*" TVSeason : has
    TVSeason "1" *-- "1..*" Episode : contains
    User "1" --> "0..*" WatchlistEntry : owns
    WatchlistEntry --> MediaItem : references
    MockMetadataProvider ..|> MetadataProvider : implements
    RedisCache ..|> CacheBackend : implements
    SQLAlchemyWatchlistRepo ..|> WatchlistRepository : implements
    CatalogService --> MetadataProvider : uses
    CatalogService --> CacheBackend : caches via
    WatchlistService --> WatchlistRepository : persists via
    WatchlistService --> CatalogService : resolves metadata
```

#### Agentic AI & Spoiler Guard Subsystem
```mermaid
classDiagram
    class SpoilerMode {
        <<enumeration>>
        STRICT
        TEASER
    }

    class SpoilerBoundary {
        +UUID media_item_id
        +int external_id
        +str title
        +WatchStatus status
        +int max_season
        +int max_episode
        +bool completed
        +allows_episode(season: int, episode: int, mode: SpoilerMode) bool
    }

    class AgentState {
        +UUID user_id
        +UUID conversation_id
        +str query
        +str intent
        +SpoilerMode spoiler_mode
        +list~SpoilerBoundary~ spoiler_boundaries
        +list~dict~ message_history
        +list~dict~ candidate_titles
        +dict next_episode_teaser
        +str draft_response
        +bool spoiler_filtered
        +int revision_count
        +str revision_feedback
    }

    class AgentOrchestrator {
        -CompiledStateGraph graph
        -CoreCatalogClient catalog_client
        -SpoilerGuard spoiler_guard
        -RedisMemoryStore memory_store
        +run(request: AgentChatRequest) AgentChatResponse
    }

    class SupervisorAgent {
        -ChatGoogleGenerativeAI llm
        +classify_intent(state: AgentState) str
    }

    class TeaserResolver {
        -CoreCatalogClient catalog_client
        +resolve_next_episode(boundary: SpoilerBoundary) dict
    }

    class SpoilerGuard {
        +validate_and_sanitize(draft: str, boundaries: list~SpoilerBoundary~, mode: SpoilerMode) tuple
    }

    class RedisMemoryStore {
        -Redis client
        +load_history(conversation_id: UUID) list~dict~
        +append_turn(conversation_id: UUID, user_msg: str, ai_msg: str) void
    }

    class ChatResponse {
        +UUID conversation_id
        +str answer
        +str intent
        +list~ReferencedTitle~ referenced_titles
        +bool spoiler_filtered
        +list~str~ warnings
    }

    AgentOrchestrator --> AgentState : manages
    AgentOrchestrator --> SupervisorAgent : routes via
    AgentOrchestrator --> TeaserResolver : fetches E+1 in TEASER mode
    AgentOrchestrator --> SpoilerGuard : enforces safety & retries
    AgentOrchestrator --> RedisMemoryStore : persists turns
    SpoilerGuard --> SpoilerBoundary : checks
    SpoilerGuard --> SpoilerMode : applies
    AgentOrchestrator ..> ChatResponse : returns
```

---

## Getting Started

### Prerequisites
- Python 3.12+
- [`uv`](https://github.com/astral-sh/uv) (fast Python package manager)

### Installation

1. **Install `uv`** (if not already installed):
   - **PowerShell (Windows)**:
     ```powershell
     powershell -ExecutionPolicy ByPass -c "irm https://astral.sh/uv/install.ps1 | iex"
     ```
   - **Pip alternative**:
     ```powershell
     pip install uv
     ```

2. **Sync dependencies and create virtual environment (AI service)**:
   ```powershell
   cd services/ai
   uv sync
   ```

3. **Configure Environment Variables**:
   ```powershell
   cp services/ai/.env.example services/ai/.env
   ```

---

## Development Commands (AI Service — `services/ai`)

### Run Development Server
```powershell
cd services/ai
uv run fastapi dev src/screensidekick/main.py
```
The API documentation will be available at:
- Swagger UI: [http://127.0.0.1:8000/docs](http://127.0.0.1:8000/docs)
- Health Check: [http://127.0.0.1:8000/health](http://127.0.0.1:8000/health)

### Run Unit and Integration Tests
```powershell
cd services/ai
uv run pytest -v
```

### Code Formatting and Linting (Ruff)
```powershell
cd services/ai
# Check code style and rules
uv run ruff check .

# Automatically apply safe fixes
uv run ruff check --fix .

# Format code
uv run ruff format .
```

---

## Project Structure
```text
screensidekick-srv/
├── docs/
│   ├── HLD.md                   # High-Level Design document
│   ├── LLD.md                   # Low-Level Design document
│   └── ADR/                     # Architecture Decision Records
│       └── 0001-modular-monolith-fastapi-foundation.md
├── services/
│   ├── core/                    # Java 21 + Spring Boot core service
│   └── ai/                      # Python 3.12+ + FastAPI + LangGraph AI service
│       ├── src/
│       │   └── screensidekick/
│       │       ├── __init__.py
│       │       ├── main.py      # Application entrypoint & lifespan
│       │       ├── config.py    # Pydantic Settings configuration
│       │       └── api/
│       │           ├── __init__.py
│       │           └── routes/
│       │               ├── __init__.py
│       │               └── health.py
│       ├── tests/
│       │   ├── __init__.py
│       │   └── unit/
│       │       ├── __init__.py
│       │       └── test_health.py
│       ├── pyproject.toml       # AI service metadata & tool configs
│       └── .env.example         # AI service env template
├── web/                         # React + TypeScript frontend (Vite)
├── .gitignore                   # Git ignore patterns
└── README.md
```

---

## Roadmap & Milestones
- [x] **Milestone 1**: Backend Foundation (FastAPI, uv, Ruff, Pytest, Health Check, HLD)
- [ ] **Milestone 2**: Movie Catalogue (Metadata Provider Adapter, Domain Models, Search APIs)
- [ ] **Milestone 3**: Watchlist & Progress Management (PostgreSQL, SQLAlchemy, Alembic)
- [ ] **Milestone 4**: First AI Integration (Cloud LLM, Structured Outputs, Tool Calling)
- [ ] **Milestone 5**: Agentic Workflow (LangGraph Supervisor, Research, Spoiler Guard)
- [ ] **Milestone 6**: Production Engineering (Redis, Observability, Docker Compose)
- [ ] **Milestone 7**: React Frontend (Vite, TypeScript, Dark Theme UI)
- [ ] **Milestone 8**: Advanced Features (Long-term memory, MCP, Evaluation)
