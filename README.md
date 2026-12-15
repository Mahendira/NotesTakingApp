# NotesTakingApp — Step 1: Spring Boot Starter & Architecture Blueprint

A backend-only Java 21 / Spring Boot 3 note-taking platform designed for progressive, step-by-step development. This branch (`step-1-spring-boot-starter`) initializes the Spring Boot starter project and documents the full **Functional Requirements**, **Event-Driven Architecture**, **Microservices Topology**, **User Action Diagrams**, and **System Design**.

---

## Step-by-Step Branch Roadmap

| Branch | Goal |
|---|---|
| `step-1-spring-boot-starter` | Minimal Spring Boot 3 / Java 21 starter project + full architecture & design README |
| `step-2-health-check` | Adds `HealthService` + `HealthController` (`GET /health`) with automated tests |
| `step-3-mvc-structure` | Adds Model (`User`, `Note`), View/DTOs (`NoteView`, `UserView`, `ApiResponse`), and Controller (`NoteController`, `UserController`) class files |
| `main` | Full production-ready API with JWT, Google (Gmail) OAuth2, custom credentials, JPA persistence, AI summarization, Swagger UI, and DigitalOcean deployment |

---

## 1. Functional Requirements

### Authentication & Identity
- **FR-1 (Local Registration & Login):** Users can register and log in with their own custom `username` and `password` (BCrypt-hashed, stateless Bearer JWT).
- **FR-2 (Google / Gmail OAuth2 Login):** Users with a Gmail account can authenticate via Google OAuth2 (`openid`, `profile`, `email`) and receive a backend JWT.
- **FR-3 (Custom Credentials for OAuth Users):** Gmail OAuth users can set their own custom `username` and `password` after sign-in so they can subsequently log in via either Google OAuth2 or local credentials.
- **FR-4 (Profile & Role Access):** Authenticated users can inspect their profile (`GET /profile`) and update credentials (`PUT /profile/credentials`); admin routes (`/admin`) require `ROLE_ADMIN`.

### Note Management
- **FR-5 (Note CRUD):** Authenticated users can create, read, update, and delete personal notes (`title`, `text`, UTC `createdAt`/`updatedAt`).
- **FR-6 (Strict Ownership Isolation):** Users can only view, modify, or delete their own notes; unauthorized access returns `403 Forbidden`.
- **FR-7 (Search, Exact Match, Pagination, Sorting):** Users can filter notes by substring (`GET /notes/search`), exact text (`GET /notes/exact`), page (`GET /notes/page`), and sort order (`GET /notes/sorted`).

### AI & Operations
- **FR-8 (AI Summarization):** Users can summarize arbitrary text (`POST /ai/summarize`) or a saved note (`POST /notes/{id}/summarize`) using an external LLM (Groq) with a deterministic local fallback.
- **FR-9 (Health & API Documentation):** Expose `GET /health` for cloud readiness probes (DigitalOcean App Platform) and interactive OpenAPI / Swagger UI (`/swagger-ui.html`).

---

## 2. Event-Driven Architecture

The platform decouples core write paths from downstream work (AI summarization, search indexing, audit logging, and notifications) through an asynchronous **Event Broker** (Kafka or RabbitMQ).

```mermaid
flowchart LR
    Client["API Client / Swagger UI / Mobile"]
    GW["API Gateway / Ingress\n(TLS, Rate Limit, JWT Edge Check)"]

    subgraph CoreServices["Microservices"]
        AuthSvc["Auth & Identity Service\n(Local Auth + Google OAuth2 + JWT)"]
        NotesSvc["Notes Service\n(CRUD, Search, Pagination)"]
        AiSvc["AI Summarization Service\n(Groq LLM + Fallback)"]
        AuditSvc["Audit & Notification Service\n(Activity Log, Alerts)"]
    end

    subgraph DataStores["Database per Service"]
        AuthDB[("Auth DB\n(PostgreSQL)")]
        NotesDB[("Notes DB\n(PostgreSQL)")]
        AuditDB[("Audit Store\n(PostgreSQL / Log Store)")]
    end

    Broker(("Event Broker\nKafka / RabbitMQ"))
    Google["Google OAuth2 / OIDC"]
    Groq["Groq LLM API"]

    Client --> GW
    GW --> AuthSvc
    GW --> NotesSvc
    GW --> AiSvc

    AuthSvc --> AuthDB
    AuthSvc <--> Google
    NotesSvc --> NotesDB
    AiSvc <--> Groq
    AuditSvc --> AuditDB

    AuthSvc -- "UserRegistered\nOAuthUserProvisioned\nCredentialsUpdated" --> Broker
    NotesSvc -- "NoteCreated\nNoteUpdated\nNoteDeleted\nSummaryRequested" --> Broker
    Broker -- "SummaryRequested" --> AiSvc
    AiSvc -- "SummaryCompleted" --> Broker
    Broker -- "SummaryCompleted" --> NotesSvc
    Broker -- "All Domain Events" --> AuditSvc
```

### Domain Event Catalog

| Event Name | Producer | Consumers | Payload Highlights |
|---|---|---|---|
| `UserRegisteredEvent` | Auth Service | Audit Service | `userId`, `username`, `authProvider`, `timestamp` |
| `OAuthUserProvisionedEvent` | Auth Service | Audit Service | `userId`, `email`, `provider=GOOGLE`, `timestamp` |
| `CredentialsUpdatedEvent` | Auth Service | Audit Service | `userId`, `username`, `passwordSet`, `timestamp` |
| `NoteCreatedEvent` | Notes Service | Audit Service, Search Indexer | `noteId`, `userId`, `title`, `createdAt` |
| `NoteUpdatedEvent` | Notes Service | Audit Service, Search Indexer | `noteId`, `userId`, `updatedAt` |
| `NoteDeletedEvent` | Notes Service | Audit Service, Search Indexer | `noteId`, `userId`, `deletedAt` |
| `NoteSummaryRequestedEvent` | Notes Service | AI Summarization Service | `requestId`, `noteId`, `userId`, `text` |
| `NoteSummaryCompletedEvent` | AI Summarization Service | Notes Service, Audit Service | `requestId`, `noteId`, `summary`, `provider` |

---

## 3. Microservices Breakdown

Each microservice owns its domain boundary and private database (Database-per-Service pattern), communicating via **synchronous REST** for low-latency reads/writes and **asynchronous domain events** for cross-service workflows.

| Service | Responsibility | Data Ownership | Sync Interface | Async Events |
|---|---|---|---|---|
| **API Gateway** | TLS termination, routing, rate limiting, CORS | None | Routes `/auth/**`, `/notes/**`, `/ai/**`, `/health` | None |
| **Auth & Identity Service** | Local signup/login, Google OAuth2 callback, JWT issuance, custom credentials | `users` table | `POST /auth/register`, `POST /auth/login`, `GET /oauth2/authorization/google`, `PUT /profile/credentials` | Publishes user lifecycle events |
| **Notes Service** | Note CRUD, ownership enforcement, search, pagination, sorting | `notes` table | `POST/GET/PUT/DELETE /notes`, `/notes/search`, `/notes/page`, `/notes/sorted` | Publishes note events; consumes `SummaryCompleted` |
| **AI Summarization Service** | Calls Groq LLM (`llama-3.1-8b-instant`) with local extractive fallback | Stateless (optional cache) | `POST /ai/summarize` | Consumes `SummaryRequested`; publishes `SummaryCompleted` |
| **Audit & Notification Service** | Immutable audit trail of auth and note actions; optional alerts | `audit_events` table | Internal query API | Consumes all domain events |

> **Modular Monolith → Microservices Path:** During Steps 1–3 and initial single-container deployment on DigitalOcean, these boundaries are organized as clean Spring packages (`controller`, `service`, `model`, `repository`, `security`) so any module can be extracted into an independent service without rewriting domain logic.

---

## 4. User Action Diagrams

### 4.1 User Journey Flow

```mermaid
flowchart TD
    Start([User Opens API / Swagger UI]) --> Choice{Choose Login Method}

    Choice -->|Local Account| Reg["POST /auth/register\n(username + password)"]
    Reg --> Login["POST /auth/login"]
    Login --> HasJWT[Receive Bearer JWT]

    Choice -->|Gmail Account| OAuth["GET /oauth2/authorization/google"]
    OAuth --> GoogleConsent["Sign in on Google\n(openid, profile, email)"]
    GoogleConsent --> Callback["GET /login/oauth2/code/google\nProvision User + Issue JWT"]
    Callback --> HasJWT

    HasJWT --> OptCreds{Set Custom Username\n& Password?}
    OptCreds -->|Yes| SetCreds["PUT /profile/credentials\nReceive Updated JWT"]
    SetCreds --> Workspace
    OptCreds -->|No| Workspace

    Workspace[Authenticated Workspace] --> Create["POST /notes\nCreate Note"]
    Workspace --> List["GET /notes\nList / Search / Page / Sort"]
    Workspace --> Update["PUT /notes/{id}\nUpdate Note"]
    Workspace --> Delete["DELETE /notes/{id}\nDelete Note"]
    Workspace --> Summarize["POST /notes/{id}/summarize\nAI Summary"]
```

### 4.2 Sequence Diagram — Gmail OAuth2 Login, Custom Credentials & Note Creation

```mermaid
sequenceDiagram
    actor User
    participant API as Notes API (Auth + Notes)
    participant Google as Google OAuth2
    participant DB as Database
    participant Broker as Event Broker

    User->>API: GET /oauth2/authorization/google
    API-->>User: 302 Redirect to Google Accounts
    User->>Google: Authenticate with Gmail & grant consent
    Google-->>API: GET /login/oauth2/code/google?code=...
    API->>Google: Exchange code for tokens & userinfo
    Google-->>API: {sub, email, name}
    API->>DB: Find or create User (provider=GOOGLE)
    API-->>Broker: Publish OAuthUserProvisionedEvent
    API-->>User: 200 OK {token: Bearer JWT, passwordSet: false}

    User->>API: PUT /profile/credentials {username, password} (Bearer JWT)
    API->>DB: Save unique username & BCrypt password hash
    API-->>Broker: Publish CredentialsUpdatedEvent
    API-->>User: 200 OK {token: New JWT, passwordSet: true}

    User->>API: POST /notes {title, text} (Bearer JWT)
    API->>DB: Insert Note owned by userId
    API-->>Broker: Publish NoteCreatedEvent
    API-->>User: 201 Created {id, title, text, createdAt, updatedAt}
```

---

## 5. System Design

### 5.1 Layered Architecture (MVC + Service + Repository)
- **Controller Layer:** HTTP routing, request validation (`@Valid`), authentication principal extraction, and standardized `ApiResponse<T>` JSON envelopes.
- **Service Layer:** Business rules, ownership checks, password hashing, JWT issuance, OAuth2 user provisioning, and AI summarization.
- **Model & Repository Layer:** Domain entities (`User`, `Note`) and Spring Data JPA repositories.
- **Cross-Cutting Concerns:** `JwtFilter`, `OAuth2AuthenticationSuccessHandler`, `GlobalExceptionHandler` (`400`, `401`, `403`, `404`, `409`, `500`), and OpenAPI/Swagger configuration.

### 5.2 Core Data Model

```mermaid
erDiagram
    USERS ||--o{ NOTES : owns
    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password "nullable for OAuth-only users"
        varchar full_name
        varchar role "ROLE_USER | ROLE_ADMIN"
        varchar auth_provider "LOCAL | GOOGLE"
        varchar provider_id "Google sub claim"
        timestamp created_at
        timestamp updated_at
    }
    NOTES {
        bigint id PK
        bigint user_id FK
        varchar title
        text text
        timestamp created_at
        timestamp updated_at
    }
```

### 5.3 Non-Functional & Deployment Design
- **Stateless API Security:** HMAC-SHA256 signed JWTs (`Authorization: Bearer <token>`) for all protected API endpoints; `server.forward-headers-strategy=framework` for HTTPS reverse proxies.
- **UTC Timestamps:** All timestamps stored and serialized as UTC `Instant` (ISO-8601).
- **Cloud Deployment:** Multi-stage Docker build + DigitalOcean App Platform (`.do/app.yaml`) with managed PostgreSQL and `/health` readiness checks.

---

## Running Step 1 Locally

```bash
./mvnw test
./mvnw spring-boot:run
```
