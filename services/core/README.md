# ScreenSidekick Core Service (`services/core`)

Reserved for the **Java 21 + Spring Boot 3.x** core microservice.

## Responsibilities
- User Authentication & Profiles (Spring Security / JWT)
- Movie & TV Catalogue (TMDB Adapter + Redis caching)
- Watchlist & Episode Progress Management (PostgreSQL + Flyway)
- API Gateway / BFF for the React frontend and orchestration calls to `services/ai`
