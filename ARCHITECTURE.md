# Architecture & Technology Selection

## Proposed Application Architecture

```mermaid
flowchart LR
    Client["REST Client / Swagger UI"] --> Security["Spring Security + JwtFilter"]
    Security --> Controllers["Controllers (REST API + Validation)"]
    Controllers --> Services["Services (Business Logic + Transactions + Events)"]
    Services --> Repositories["Repositories (Spring Data JPA)"]
    Repositories --> DB[("H2 / PostgreSQL Database")]
```

## Technology Selection

| Technology | Reasoning |
|---|---|
| Java 21 | Strong typing, modern records, object-oriented design, and long-term support |
| Spring Boot 3 | Reduces infrastructure boilerplate and provides an integrated web/security/data framework |
| Maven | Reproducible builds and declarative dependency management |
| Spring Data JPA | Eliminates repetitive SQL/DAO boilerplate while supporting relational integrity |
| H2 | Zero external setup for local development and tests; seamlessly swappable with PostgreSQL/MySQL |
| Spring Security | Battle-tested authentication and authorization instead of custom crypto/auth plumbing |
| JWT | Stateless API authentication without server-side sessions |
| JUnit 5 & Mockito | Fast, isolated unit and MockMvc integration tests |
| Swagger / OpenAPI | Auto-generated API documentation and interactive endpoint testing |

## Why Not Microservices?
The current requirements do not justify the operational complexity of multiple services (network latency, distributed transactions, service discovery, separate deployments). Starting with a **modular monolith** with strict package boundaries lets us move quickly while keeping the option to extract modules into independent services if scaling or team boundaries later justify it.

## Decision Framework (What / Why / Trade-off / Verification)

| Principle | Example |
|---|---|
| **What** | Stateless JWT authentication |
| **Why** | REST API needs authenticated access without maintaining server-side sessions |
| **Trade-off** | Tokens require expiration management and an explicit revocation strategy if needed |
| **Verification** | Automated tests for valid, expired, invalid, and missing tokens |

## ADR-001: Use Modular Monolith

- **Decision:** Use a single Spring Boot application with separate `controller`, `service`, `repository`, `model`, `dto`, `security`, `config`, and `exception` packages.
- **Reason:** The application has a small, cohesive business domain; microservices would introduce unnecessary operational complexity.
- **Trade-off:** Modules cannot be deployed or scaled independently.
- **Future:** Extract modules into independent services if scaling or business requirements justify it.

## ADR-002: In-Process Domain Events (Before Introducing a Message Broker)

- **Decision:** Publish domain events (`NoteCreatedEvent`, `NoteUpdatedEvent`, `NoteDeletedEvent`) in-process using Spring's `ApplicationEventPublisher` and handle side effects in dedicated listeners (`NoteAuditListener`).
- **Reason:** Decouples core note operations from secondary concerns (auditing, notifications, analytics) without adding Kafka/RabbitMQ infrastructure prematurely.
- **Trade-off:** Events are not durable across JVM crashes and do not cross process boundaries.
- **Future:** When external services need reliable asynchronous delivery, introduce the **Transactional Outbox** pattern backed by a message broker (Kafka / RabbitMQ).

---

## Architecture FAQs (with Notes Taking App Examples)

### 1. Why a modular monolith instead of microservices?
> "The application has a small, cohesive domain, so a modular monolith keeps deployment and data management simple while we validate the product. I'd reconsider microservices if a module needed independent scaling or releases, or if team boundaries made the monolith a bottleneck. I'd want evidence of that pressure before accepting the costs of network failures, distributed observability, and data consistency."

**How this applies to Notes Taking App:**
- Both user authentication (`AuthController`, `UserService`, `UserRepository`) and note management (`NoteController`, `NoteService`, `NoteRepository`) run inside a single deployable artifact (`NotesApiApplication`) backed by one relational schema (`users` and `notes` tables with a foreign key `notes.user_id -> users.id`).
- If an AI summarization or full-text search feature later experiences heavy CPU/GPU load compared to regular CRUD traffic, that specific capability can be extracted into its own service once metrics prove the monolith is a bottleneck.

### 2. How would you enforce module boundaries?
> "I'd organize code around business capabilities, expose each module through a small public interface, and keep its implementation details private. Other modules should use that interface rather than reaching into its repositories or tables. I'd reinforce the boundaries with architecture tests and code review."

**How this applies to Notes Taking App:**
- `NoteService` does not inject `UserRepository` directly; instead, it calls `UserService.getByUsername(username)` to resolve the authenticated owner.
- Controllers (`NoteController`, `AuthController`, `ProfileController`) never access repositories or return JPA entities (`User`, `Note`) — they only accept/return DTO records (`NoteRequest`, `NoteResponse`, `RegisterRequest`, `AuthResponse`, `ApiResponse`).
- As the codebase grows, ArchUnit tests (or Spring Modulith verification) can enforce rules such as "classes in `controller` must not depend on `repository`" and "`NoteService` must not access `UserRepository` directly."

### 3. How does a request flow through the application?
> "The security filter authenticates the request, then the controller handles HTTP concerns and input validation. The service layer applies business rules and coordinates the use case, while repositories handle persistence. I'd keep transaction boundaries around service-level operations so a use case succeeds or fails consistently."

**How this applies to Notes Taking App:**
For `POST /notes` with `Authorization: Bearer <token>` and JSON `{"title": "Sprint Plan", "text": "Finish API"}`:
1. **`JwtFilter`** (registered before `UsernamePasswordAuthenticationFilter` in `SecurityConfig`) extracts and validates the Bearer token via `JwtService`, loads the user via `CustomUserDetailsService`, and populates `SecurityContextHolder`.
2. **`NoteController.createNote`** binds and validates `NoteRequest` (`@Valid` checks `@NotBlank` on `text` and `@Size(max = 200)` on `title`) and reads the caller's username from Spring Security's `Authentication` (never from a client-supplied user ID).
3. **`NoteService.createNote`** runs inside `@Transactional`, resolves the `User`, saves the `Note` via `NoteRepository.save(...)`, publishes `NoteCreatedEvent`, and maps the entity to `NoteResponse`.
4. **`GlobalExceptionHandler`** translates any validation or domain exception into a consistent `ApiResponse` JSON payload with the appropriate HTTP status (`400`, `401`, `403`, `404`, `409`, `500`).

### 4. How does JWT authentication work?
> "The client sends a bearer token. The security filter validates its signature, issuer, audience, and expiration, then establishes the authenticated principal for the request. Access tokens should be short-lived. If refresh tokens are needed, I'd protect and rotate them, and provide a revocation strategy—for example, token versioning or a server-side denylist—based on the product's security requirements."

**How this applies to Notes Taking App:**
- `POST /auth/register` and `POST /auth/login` hash/verify passwords with BCrypt (`PasswordEncoder`) and issue an HMAC-SHA signed JWT via `JwtService.generateToken(user)` containing `sub` (username), `uid`, `role`, `iat`, and `exp` (`app.jwt.expiration-ms`).
- `SecurityConfig` sets `SessionCreationPolicy.STATELESS`, permitting `/health`, `/auth/**`, and Swagger endpoints while requiring a valid Bearer token for `/profile` and `/notes/**`.
- On every protected request, `JwtFilter` calls `jwtService.isValid(token)` and `jwtService.extractUsername(token)` to set the `UsernamePasswordAuthenticationToken` in `SecurityContextHolder`.
- For production hardening, `app.jwt.expiration-ms` can be shortened (e.g., 15 minutes) alongside rotating refresh tokens and a `tokenVersion` column on `User` to support immediate logout/revocation.

### 5. How do you prevent users from accessing each other's notes?
> "Authentication tells us who the caller is; authorization must still verify that the note belongs to that user. I'd scope note lookups and updates by both note ID and authenticated user ID, rather than loading by note ID alone. I'd test cross-user read, update, and delete attempts and return a consistent not-found or forbidden response."

**How this applies to Notes Taking App:**
- `NoteController` derives the caller solely from `Authentication.getName()` (populated from the verified JWT), so a client cannot spoof another user's ID in the request body or query params.
- `GET /notes` calls `noteRepository.findByUserOrderByUpdatedAtDesc(user)`, returning only notes belonging to the authenticated user.
- `GET /notes/{id}`, `PUT /notes/{id}`, and `DELETE /notes/{id}` route through `NoteService.getOwnedNote(username, id)`, which checks `note.getUser().getId().equals(user.getId())` and throws `ForbiddenException` (`403 Forbidden`) if another user owns the note, or `ResourceNotFoundException` (`404 Not Found`) if it does not exist.
- Both `NoteCrudTest` and `EndToEndWorkflowVerificationTest` explicitly verify that User B receives `403 Forbidden` when attempting to access User A's note.

### 6. What does 'events' mean in the service layer?
> "For events within one application, I'd use in-process events only when they help decouple modules; they aren't a substitute for a durable message broker. If an event must reliably trigger external work, I'd persist it with the business change using an outbox pattern, then publish it asynchronously with retries and idempotent consumers."

**How this applies to Notes Taking App:**
- `NoteService` injects Spring's `ApplicationEventPublisher` and publishes `NoteCreatedEvent`, `NoteUpdatedEvent`, and `NoteDeletedEvent` during note mutations.
- `NoteAuditListener` subscribes via `@EventListener` to record structured audit entries (`NOTE_CREATED noteId=... user=...`), keeping auditing completely decoupled from core CRUD logic.
- If a future requirement must reliably notify an external search indexer or email service, `NoteService` would write an `outbox_events` row in the same `@Transactional` database commit as `noteRepository.save(note)`, and a background relay would publish to Kafka/RabbitMQ with retries and idempotent consumers.

### 7. How would you keep data consistent across repositories or modules?
> "Within the monolith and a single relational database, I'd use one transaction for a use case that needs atomic updates. I'd avoid modules modifying each other's data directly. If a capability later moves to a separate service, I'd avoid distributed transactions and use explicit APIs or asynchronous events with eventual consistency and compensating actions where appropriate."

**How this applies to Notes Taking App:**
- Write use cases (`UserService.register`, `NoteService.createNote`, `NoteService.updateNote`, `NoteService.deleteNote`) are annotated with `@Transactional`, so any database constraint failure or runtime exception rolls back the entire operation atomically within the single relational database.
- Foreign key integrity (`notes.user_id -> users.id`) and unique constraints (`users.username`, `users.email`) are enforced at the database level in `User` and `Note`.
- If a future `Notifications` or `AI Summary` service is extracted, it would subscribe to `NoteCreatedEvent` asynchronously (eventual consistency) rather than participating in a two-phase commit with the Notes database.

### 8. Why use H2, and how would you catch database differences?
> "H2 is convenient for fast local development and tests, but it can behave differently from PostgreSQL. I'd run integration tests against the production database engine—often with a disposable test instance—and use the same schema migrations across environments. H2 would be a convenience, not the only evidence that database behavior is correct."

**How this applies to Notes Taking App:**
- `application.properties` configures in-memory H2 (`jdbc:h2:mem:notesdb`) so `./mvnw test` and `./mvnw spring-boot:run` work immediately with zero external setup, and `@DataJpaTest` (`RepositoryPersistenceTest`) executes in milliseconds.
- Because H2 can differ from PostgreSQL on SQL dialect, `TEXT` columns (`@Column(columnDefinition = "TEXT")` on `Note.text`), case-sensitive unique indexes, and timestamp precision, production readiness adds Testcontainers with a real PostgreSQL container in CI running the exact same schema migrations.

### 9. What tests would you write?
> "I'd unit-test business rules in the service layer, test controller behavior and security with MockMvc, and run integration tests for persistence and transaction behavior against the target database. I'd include cases for invalid input, unauthenticated requests, expired or invalid tokens, and attempts to access another user's notes."

**How this applies to Notes Taking App:**
The test suite covers each layer and edge case:
- **Context & Health:** `NotesApiApplicationTests`, `SystemControllerTest` (`GET /health -> 200 {"status":"UP"}`).
- **OpenAPI Contract:** `SwaggerIntegrationTest` (`GET /v3/api-docs`).
- **Persistence:** `RepositoryPersistenceTest` (`@DataJpaTest` verifying `User`/`Note` mapping and queries).
- **Auth & Security:** `AuthAndJwtTest` (registration, BCrypt password hashing, duplicate username `409`, bad password `401`, valid login, `/profile`, missing/invalid/expired JWT `401`).
- **CRUD & Ownership:** `NoteCrudTest` and `EndToEndWorkflowVerificationTest` (full create/read/update/delete lifecycle + User B accessing User A's note returning `403`, deleted note returning `404`).
- **Validation & Errors:** `ValidationAndExceptionTest` (invalid username/email/password and blank note text returning `400`, missing note `404`, duplicate user `409`).
- **Domain Events:** `DomainEventTest` (verifying `NoteAuditListener` receives created/updated/deleted events).

### 10. How would you handle migrations and production configuration?
> "I'd use a versioned migration tool such as Flyway or Liquibase, review migrations as code, and apply them in a controlled deployment process. Environment-specific settings and secrets should come from configuration or a secret manager, not source control. I'd test migrations against a production-like database before release and have a recovery plan for failed deployments."

**How this applies to Notes Taking App:**
- Locally, `application.properties` uses `spring.jpa.hibernate.ddl-auto=update` for rapid prototyping; for production, this switches to `spring.jpa.hibernate.ddl-auto=validate` with versioned Flyway migrations under `src/main/resources/db/migration/` (e.g., `V1__create_users_and_notes.sql`).
- Secrets and runtime settings already support environment overrides (`PORT`, `JWT_SECRET`, `JWT_EXPIRATION_MS`) so production deployments (such as DigitalOcean App Platform via `.do/app.yaml` on `main`) inject secrets from the platform's secret manager rather than committing them to Git.

### 11. What would you monitor in production?
> "I'd track request rate, latency, error rate, database health, and resource usage, with structured logs and correlation IDs to trace a request across layers. I'd define alerts around user-impacting symptoms, not just infrastructure thresholds. If services are later split, distributed tracing becomes more important for following requests across network boundaries."

**How this applies to Notes Taking App:**
- `GET /health` provides a lightweight readiness/liveness probe for load balancers and container orchestrators.
- For production, adding `spring-boot-starter-actuator` + Micrometer/Prometheus exposes HTTP request rate, p95/p99 latency, 4xx/5xx error rates, HikariCP connection pool metrics, and JVM memory/GC stats.
- Adding a servlet filter that injects an `X-Request-Id` into SLF4J MDC lets every log line — from `JwtFilter` through `NoteService` and `NoteAuditListener` — be correlated for a single user request.

### 12. Which module would you extract first, and how?
> "I wouldn't choose a module until there's a measured reason to extract it. I'd look for a capability with a clear boundary and independent scaling or release needs. I'd first define its API and data ownership, then route a small slice of traffic through the new service, verify behavior and observability, and migrate incrementally while preserving the existing client contract."

**How this applies to Notes Taking App:**
- Between Auth (`UserService`) and Notes (`NoteService`), neither currently warrants extraction.
- If a compute-heavy or externally dependent capability — such as AI Note Summarization (present on `main`) or an asynchronous Audit/Notification pipeline — later exhibits different scaling or deployment cadences, it is the cleanest first candidate: it has a narrow interface (receives note text or `NoteCreatedEvent`), owns no core `users`/`notes` tables, and can be rolled out behind the existing REST endpoints using the Strangler Fig pattern without changing the client contract.

### 13. What assumption are you least certain about, and how would you validate it?
> "I'm least certain that the current business domain and expected growth will remain small enough for a single deployment. I'd validate that by measuring real usage, identifying which parts drive load or slow releases, and gathering feedback from the team as the codebase grows. Until that evidence points to a specific bottleneck, I'd keep the modular monolith and preserve clear boundaries so extraction remains feasible."

**How this applies to Notes Taking App:**
- Right now, `REQUIREMENTS.md` assumes a single backend REST service with H2/PostgreSQL is sufficient for user auth and personal note CRUD.
- We validate that assumption in production by tracking endpoint latency, database query load (e.g., full-text search on `notes.text`), and team deployment frequency. Because packages (`controller`, `service`, `repository`, `security`, `event`) and DTO boundaries are already kept clean, we can stay on the modular monolith until real telemetry identifies a concrete bottleneck worth extracting.
