# ScreenSidekick AI Service (`services/ai`)

**Python 3.12+ + FastAPI + LangGraph** agentic AI microservice for ScreenSidekick.

## Responsibilities
- Multi-agent orchestration via LangGraph (`Supervisor`, `Research`, `Recommendation`, `Spoiler Guard`)
- Google Gemini integration via `langchain-google-genai`
- Deterministic-first spoiler protection against user viewing boundaries
- Grounded catalogue lookups against `services/core`

## Quick Start

```powershell
cd services/ai
uv sync
cp .env.example .env   # add GEMINI_API_KEY
uv run pytest -v
uv run fastapi dev src/screensidekick/main.py
```
