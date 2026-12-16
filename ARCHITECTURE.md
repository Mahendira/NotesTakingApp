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
