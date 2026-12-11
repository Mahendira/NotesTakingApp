# NotesTakingApp — Java Backend Note-Taking API (JWT + Google OAuth2)

A backend-only Java 21 / Spring Boot 3 REST API for managing personal notes with stateless JWT authentication, Google (Gmail) OAuth2 login, custom username/password setup, AI summarization, Swagger UI, and DigitalOcean App Platform deployment.

## Tech Stack
- **Java 21**, **Spring Boot 3.4.5**
- **Spring Security** (Stateless JWT via `jjwt` + **Google OAuth2 Client**)
- **Spring Data JPA / Hibernate** — embedded **H2** by default; **PostgreSQL** (`postgres` profile, used on DigitalOcean) and **MySQL** (`mysql` profile) ready
- **Springdoc OpenAPI / Swagger UI** (`/swagger-ui.html`)
- **AI Summarization** — Groq API (`llama-3.1-8b-instant`) with automatic local extractive fallback when `GROQ_API_KEY` is unset

## Quick Start (Local)

```bash
./mvnw spring-boot:run
```

Open Swagger UI at `http://localhost:8080/swagger-ui.html`.

Run the test suite:

```bash
./mvnw test
```

## Authentication & Google (Gmail) OAuth2

### 1. Username & Password Registration / Login
- `POST /auth/register` — create a local account with your own `username`, optional `email`, and `password` (returns JWT).
- `POST /auth/login` — log in with `username` or `email` + `password` (returns JWT).

### 2. Google (Gmail) OAuth2 Login
Configure OAuth 2.0 Web Application credentials in [Google Cloud Console](https://console.cloud.google.com/apis/credentials):
- **Authorized redirect URI (local):** `http://localhost:8080/login/oauth2/code/google`
- **Authorized redirect URI (DigitalOcean):** `https://<your-app>.ondigitalocean.app/login/oauth2/code/google`

Set environment variables:
```bash
export GOOGLE_CLIENT_ID="your-google-client-id.apps.googleusercontent.com"
export GOOGLE_CLIENT_SECRET="your-google-client-secret"
```

Then:
- **Browser OAuth2 flow:** open `GET /oauth2/authorization/google` → sign in with Gmail → callback `/login/oauth2/code/google` provisions the user and returns a JSON `ApiResponse<AuthResponse>` containing a Bearer JWT (or redirects to `OAUTH2_REDIRECT_URI?token=<jwt>` if configured).
- **ID token exchange:** `POST /auth/oauth2/google/token` with `{"idToken": "<google-id-token>"}`.
- **Local demo without Google credentials:** `POST /auth/oauth2/demo/google` with `{"email": "you@gmail.com", "fullName": "Your Name"}` (enabled locally via `OAUTH2_DEMO_ENABLED=true`, disabled in `.do/app.yaml`).

### 3. Setting Custom Username & Password (for Google or Local Users)
- `PUT /profile/credentials` (with `Authorization: Bearer <jwt>`):
  - Google OAuth users can set their own `username` and `password` without providing `currentPassword`, allowing them to log in afterward via either Google OAuth2 or `POST /auth/login`.
  - Users who already have a password must provide `currentPassword`.

## API Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/` | Public | API overview & links |
| `GET` | `/health` | Public | Health check for DigitalOcean |
| `GET` | `/swagger-ui.html` | Public | Interactive Swagger UI |
| `POST` | `/auth/register` | Public | Register with custom username & password |
| `POST` | `/auth/login` | Public | Login with username/email & password |
| `GET` | `/oauth2/authorization/google` | Public | Start Google (Gmail) OAuth2 login |
| `POST` | `/auth/oauth2/google/token` | Public | Exchange Google ID token for JWT |
| `GET` | `/auth/oauth2/info` | Public | Inspect OAuth2 endpoints & config status |
| `GET` | `/profile` | Bearer JWT | Get current user profile |
| `PUT` | `/profile/credentials` | Bearer JWT | Set/update custom username & password |
| `POST` | `/notes` | Bearer JWT | Create a note |
| `GET` | `/notes` | Bearer JWT | List user's notes |
| `GET` | `/notes/{id}` | Bearer JWT | Get a note by ID |
| `PUT` | `/notes/{id}` | Bearer JWT | Update a note |
| `DELETE` | `/notes/{id}` | Bearer JWT | Delete a note |
| `GET` | `/notes/search?text=...` | Bearer JWT | Case-insensitive search |
| `GET` | `/notes/exact?text=...` | Bearer JWT | Exact text match |
| `GET` | `/notes/page?page=0&size=10` | Bearer JWT | Paginated notes |
| `GET` | `/notes/sorted?direction=asc` | Bearer JWT | Alphabetically sorted notes |
| `POST` | `/notes/{id}/summarize` | Bearer JWT | Summarize a saved note |
| `POST` | `/ai/summarize` | Bearer JWT | Summarize arbitrary text |
| `GET` | `/admin` | `ROLE_ADMIN` | Admin-only endpoint |

## Deploy to DigitalOcean App Platform

The repository includes a multi-stage `Dockerfile` and `.do/app.yaml` with a managed PostgreSQL database (`db`) and `/health` check.

1. In DigitalOcean App Platform, create an app from `Mahendira/NotesTakingApp` (`main` branch) or run:
   ```bash
   doctl apps create --spec .do/app.yaml
   ```
2. In the DigitalOcean App dashboard (**Settings → App-Level / Component Environment Variables**), set the secrets:
   - `JWT_SECRET` (random string, 32+ characters)
   - `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`
   - `GROQ_API_KEY` (optional; falls back to local extractive summary if omitted)
3. Add `https://<your-app>.ondigitalocean.app/login/oauth2/code/google` as an Authorized Redirect URI in Google Cloud Console.
