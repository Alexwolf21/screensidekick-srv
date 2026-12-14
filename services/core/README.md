# ScreenSidekick Core Service (`services/core`)

**Java 21 + Spring Boot 3.4** core microservice for ScreenSidekick.

## Responsibilities
- User Authentication & Profiles (Spring Security / JWT)
- Movie & TV Catalogue (Metadata Provider Adapter + Redis caching)
- Watchlist & Episode Progress Management (PostgreSQL + Flyway)
- Chat BFF / Gateway calling `services/ai` with Resilience4j circuit breaking

## Quick Start

1. Start **PostgreSQL 16** and **Redis** from the repo root:
   ```powershell
   docker compose up -d
   ```

2. Configure environment variables (optional—defaults match `docker-compose.yml`):
   ```powershell
   cp .env.example .env
   ```

3. Run the service (Flyway automatically applies `db/migration/V1__init_schema.sql` on startup):
   ```powershell
   cd services/core
   mvn spring-boot:run
   ```

4. Health & API Docs:
   - Health: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
   - Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
