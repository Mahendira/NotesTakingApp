# NotesTakingApp — Step 1: Requirements

This branch (`step-1-requirements`) captures the initial functional requirements, non-functional requirements, and assumptions before making architectural or technology decisions.

See [REQUIREMENTS.md](REQUIREMENTS.md) for the full requirements specification.

## 11-Step Branch Progression
1. `step-1-requirements` — Requirements, non-functional requirements, and assumptions
2. `step-2-architecture` — Modular monolith architecture, technology selection, and ADR-001
3. `step-3-project-init` — Minimal Spring Boot 3 / Java 21 project initialization and package layout
4. `step-4-health-check-and-first-test` — Vertical slice: `SystemController` (`GET /health`) + first MockMvc test
5. `step-5-swagger-integration` — OpenAPI / Swagger UI integration and verification
6. `step-6-database-design` — JPA entities (`User`, `Note`) and Spring Data repositories
7. `step-7-auth-and-jwt` — Registration, login, profile, Spring Security, and stateless JWT
8. `step-8-notes-crud` — Notes CRUD (`POST`, `GET`, `GET/{id}`, `PUT/{id}`, `DELETE/{id}`) with ownership enforcement
9. `step-9-validation-and-exceptions` — Bean Validation + `GlobalExceptionHandler` (`400`, `401`, `403`, `404`, `409`, `500`)
10. `step-10-domain-events` — In-process domain events (`ApplicationEventPublisher`) + audit listener & ADR-002
11. `step-11-final-verification-and-docs` — Full end-to-end workflow verification test and complete documentation
