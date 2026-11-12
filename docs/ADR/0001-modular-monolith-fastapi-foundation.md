# ADR 0001: Modular Monolith Architecture and FastAPI Backend Foundation

## Status
Accepted

## Date
2026-11-13

## Context
ScreenSidekick is an entertainment companion application that integrates movie/TV catalog metadata, watchlist and viewing progress tracking, and multi-agent AI workflows (recommendations, research, and spoiler prevention).

At this initial stage, we must choose an architectural structure and backend framework that balances:
1. Fast developer iteration and rapid feature delivery.
2. Clear module boundaries that prevent architectural decay.
3. Native support for asynchronous I/O (critical for streaming LLM calls and third-party API lookups).
4. Strong typing, validation, and automated API documentation.

## Decision
1. **Adopt a Modular Monolith Architecture**:
   Organize the backend as a single codebase with clearly segregated domain modules (`catalog`, `watchlist`, `agents`, `integrations`, `db`). All communication between modules initially happens via internal Python interfaces rather than network calls (HTTP/gRPC/queues).

2. **Select FastAPI and Python 3.12+**:
   Use FastAPI with Pydantic v2 and Python 3.12+. FastAPI provides native `async/await` concurrency, automatic OpenAPI/Swagger documentation, and Pydantic-powered schema validation.

3. **Adopt `uv` for Dependency and Environment Management**:
   Use Astral's `uv` toolchain instead of `pip` + `virtualenv` or Poetry to provide high-speed package resolution, cross-platform reproducibility, and standard PEP 517/621 `pyproject.toml` configuration.

4. **Code Quality Standards with Ruff**:
   Standardize on Ruff for formatting and linting to ensure clean, PEP 8 compliant, type-annotated code across the repository.

## Alternatives Considered
- **Microservices**: Decomposing catalog, watchlist, and AI agents into separate services immediately was rejected. It introduces premature network latency, distributed transaction overhead, complex deployment orchestration, and slower development speed before domain boundaries have stabilized.
- **Flask**: Mature and simple, but lacks native async request handling, built-in Pydantic integration, and automatic OpenAPI generation.
- **Django**: Provides an extensive "batteries-included" ecosystem, but is heavier than necessary, has historical baggage around async views and ORM, and is less aligned with modern micro-agent AI pipelines.

## Consequences
### Positive
- Unified codebase with fast build, test, and lint cycles.
- Low operational complexity: a single container/process for local development and deployment.
- High async throughput for concurrent LLM and third-party API operations.
- Clean separation allows future extraction of high-load components into microservices if needed.

### Negative / Trade-offs
- In-process module boundaries require strict code review discipline to prevent circular imports or tight coupling.
- Monolith scaling is vertical or horizontal across the entire service, rather than scaling individual modules independently.

