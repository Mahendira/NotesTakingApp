# Requirements — Notes Taking API

## Functional Requirements
- Users can register and log in.
- Authenticated users can create notes.
- Users can retrieve, update, and delete their notes.
- Users cannot access another user's notes.

## Non-Functional Requirements
- Secure authentication and authorization.
- Input validation.
- Maintainability and testability.
- Database persistence.
- Consistent API responses and exception handling.

## Assumptions
- Backend-only REST application.
- A single application (modular monolith) is sufficient for the initial requirements.
- H2 database is adequate for local development and demonstration.
- Google OAuth2 and AI summarization are optional enhancements unless specifically requested.

## Reasoning
Establishing a clear understanding of the functional scope, non-functional constraints, and assumptions before making technical or architectural decisions prevents over-engineering and keeps every implementation step traceable to a concrete requirement.
