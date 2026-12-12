# ScreenSidekick

ScreenSidekick is a personal AI entertainment companion for movies and television shows. It helps users discover content, track watch progress, maintain a watchlist, and interact with specialized AI agents with deterministic spoiler protection.

## Core Features
- **Movie & TV Catalogue**: Search and explore rich metadata from TMDB.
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
- **Persistence**: PostgreSQL (owned by `core`) & Redis (shared/logical DBs for caching and AI state).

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
- [ ] **Milestone 2**: Movie Catalogue (TMDB Adapter, Domain Models, Search APIs)
- [ ] **Milestone 3**: Watchlist & Progress Management (PostgreSQL, SQLAlchemy, Alembic)
- [ ] **Milestone 4**: First AI Integration (Cloud LLM, Structured Outputs, Tool Calling)
- [ ] **Milestone 5**: Agentic Workflow (LangGraph Supervisor, Research, Spoiler Guard)
- [ ] **Milestone 6**: Production Engineering (Redis, Observability, Docker Compose)
- [ ] **Milestone 7**: React Frontend (Vite, TypeScript, Dark Theme UI)
- [ ] **Milestone 8**: Advanced Features (Long-term memory, MCP, Evaluation)
