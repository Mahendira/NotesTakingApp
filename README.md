# Notes Taking API — Step-by-Step Build

Backend-only Java 21 / Spring Boot 3 REST API for note-taking with stateless JWT authentication, user-scoped ownership isolation, Bean Validation, centralized exception handling, and in-process domain events.

## Quick Start

### Prerequisites
- Java 21

### Run the Application
```bash
./mvnw spring-boot:run
```
- Health check: `GET http://localhost:8080/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### Run All Tests
```bash
./mvnw test
```

## API Endpoints

| Method | Path | Auth | Success Status | Description |
|---|---|---|---|---|
| `GET` | `/health` | Public | `200 OK` | Service health check (`{"status":"UP"}`) |
| `POST` | `/auth/register` | Public | `201 Created` | Register a new user and return JWT |
| `POST` | `/auth/login` | Public | `200 OK` | Authenticate with username/password and return JWT |
| `GET` | `/profile` | Bearer JWT | `200 OK` | Fetch authenticated user's profile |
| `POST` | `/notes` | Bearer JWT | `201 Created` | Create a note for the authenticated user |
| `GET` | `/notes` | Bearer JWT | `200 OK` | List all notes owned by the authenticated user |
| `GET` | `/notes/{id}` | Bearer JWT | `200 OK` | Fetch a single note (403 if owned by another user, 404 if missing) |
| `PUT` | `/notes/{id}` | Bearer JWT | `200 OK` | Update a note owned by the authenticated user |
| `DELETE` | `/notes/{id}` | Bearer JWT | `200 OK` | Delete a note owned by the authenticated user |

### Error Status Mappings (`GlobalExceptionHandler`)
- `400 Bad Request` — Bean Validation failures (`@Valid`)
- `401 Unauthorized` — Missing, invalid, or expired JWT / bad credentials
- `403 Forbidden` — Attempting to read, update, or delete another user's note
- `404 Not Found` — Note or user not found
- `409 Conflict` — Duplicate username or email
- `500 Internal Server Error` — Unexpected server error

## Architecture Decisions

See [`REQUIREMENTS.md`](./REQUIREMENTS.md) and [`ARCHITECTURE.md`](./ARCHITECTURE.md) for the full design and ADRs:
- **ADR-001 (Modular Monolith):** Single Spring Boot application with strict package boundaries (`controller`, `service`, `repository`, `model`, `dto`, `security`, `config`, `exception`, `event`) instead of premature microservices.
- **ADR-002 (In-Process Domain Events):** Uses Spring's `ApplicationEventPublisher` + `NoteAuditListener` to decouple core note operations from auditing/side effects without adding Kafka prematurely.

## Step-by-Step Branch Progression

| Step | Branch | Summary |
|---|---|---|
| 1 | `step-1-requirements` | Functional & non-functional requirements and assumptions (`REQUIREMENTS.md`) |
| 2 | `step-2-architecture` | Modular monolith architecture, tech selection, and ADR-001 (`ARCHITECTURE.md`) |
| 3 | `step-3-project-init` | Minimal Spring Boot 3 / Java 21 project initialization and package layout |
| 4 | `step-4-health-check-and-first-test` | Vertical slice: `SystemController` (`GET /health`) + first MockMvc test |
| 5 | `step-5-swagger-integration` | Springdoc OpenAPI / Swagger UI integration and verification test |
| 6 | `step-6-database-design` | JPA entities (`User`, `Note`), H2 config, and Spring Data repositories |
| 7 | `step-7-auth-and-jwt` | Registration, login, profile, BCrypt, Spring Security, and stateless JWT |
| 8 | `step-8-notes-crud` | Notes CRUD (`POST`, `GET`, `GET/{id}`, `PUT/{id}`, `DELETE/{id}`) with ownership isolation |
| 9 | `step-9-validation-and-exceptions` | Bean Validation, custom domain exceptions, and `GlobalExceptionHandler` |
| 10 | `step-10-domain-events` | In-process domain events, `NoteAuditListener`, and ADR-002 |
| 11 | `step-11-final-verification-and-docs` | Full end-to-end verification test and complete documentation |

## Assumptions & Limitations
- Uses an in-memory H2 database by default for zero-setup local development and tests (data resets on restart).
- JWT secret falls back to a local default if `JWT_SECRET` is not set; always supply a strong 256-bit `JWT_SECRET` in production.
- In-process domain events are not durable across JVM restarts.

## Future Enhancements
- Production database (PostgreSQL / MySQL) with Flyway/Liquibase migrations.
- Google OAuth2 login and custom credentials for OAuth users (implemented on `main`).
- AI note summarization (implemented on `main`).
- Transactional Outbox + Kafka/RabbitMQ when external consumers require durable event delivery.
- Containerization and DigitalOcean App Platform deployment (implemented on `main`).
