# thesis-backend

REST API backend for the thesis project.

| Layer | Technology |
|---|---|
| Language / framework | Java 25 LTS, Spring Boot 4.2 |
| Database | PostgreSQL |
| Data access | Spring Data JPA, Hibernate |
| Security | Spring Security, JWT |
| Build | Gradle 9 (wrapper included) |
| Migrations | Flyway |
| API docs | Swagger / OpenAPI |

> Docker / Docker Compose are planned but not set up yet.

> **🧑‍🏫 AI assistants are read-only here.** This is a practice project — you write the code.
> Claude, Codex, Antigravity, Gemini, Cursor, Copilot, etc. may explore, explain, show
> example code and review your work, and may edit `.md` / `.json` docs — but never code.
> See [AGENTS.md](AGENTS.md)
> and [AI assistant policy](#ai-assistant-policy).

---

## Table of contents

- [Prerequisites](#prerequisites)
- [Run on Windows (Git Bash)](#run-on-windows-git-bash)
- [Run on macOS](#run-on-macos)
- [Check that it works](#check-that-it-works)
- [Everyday commands](#everyday-commands)
- [Troubleshooting](#troubleshooting)
- [Project structure](#project-structure)
- [Conventions](#conventions)
- [Environment variables](#environment-variables)
- [AI assistant policy](#ai-assistant-policy)
- [Code quality rules](docs/CODE_QUALITY.md) — read before your first PR

---

## Prerequisites

| Tool | Version |
|---|---|
| JDK | 25 |
| PostgreSQL | 15 or newer |
| Git | any |

Gradle does **not** need to be installed — the project uses the Gradle wrapper (`./gradlew`),
which downloads the right version on first run.

---

## Run on Windows (Git Bash)

Run all commands from the project folder in **Git Bash** (or the bash terminal in VS Code).

**1. Install (once)**

- JDK 25 — https://www.oracle.com/java/technologies/downloads/ or https://adoptium.net
- PostgreSQL — https://www.postgresql.org/download/windows/ (remember the password you set for `postgres`)

**2. Create the database (once)** — enter your `postgres` password when asked:

```bash
"/c/Program Files/PostgreSQL/18/bin/psql.exe" -U postgres -c "CREATE DATABASE thesis_db;"
```

> Change `18` to your installed PostgreSQL version. You can also create it in pgAdmin or DBeaver.

**3. Create your `.env` (once)**

```bash
cp .env.example .env
```

Open `.env` and set your password:

```properties
DB_USERNAME=postgres
DB_PASSWORD=your_postgres_password
```

**4. Run**

```bash
./gradlew bootRun
```

The first run downloads Gradle and the dependencies, so it can take a few minutes.
The app is ready when the log shows `Started ThesisBackendApplication`.

---

## Run on macOS

Run all commands from the project folder in **Terminal**.

**1. Install (once)** — with [Homebrew](https://brew.sh):

```bash
brew install openjdk@25 postgresql@18
brew services start postgresql@18
```

Make JDK 25 visible to the system:

```bash
sudo ln -sfn "$(brew --prefix openjdk@25)/libexec/openjdk.jdk" /Library/Java/JavaVirtualMachines/openjdk-25.jdk
java -version   # should print 25
```

**2. Create the database (once)**

```bash
createdb thesis_db
```

> Homebrew's PostgreSQL uses your macOS username as the database user, with no password.

**3. Create your `.env` (once)**

```bash
cp .env.example .env
```

Open `.env` and set:

```properties
DB_USERNAME=your_mac_username     # the output of: whoami
DB_PASSWORD=
```

**4. Run**

```bash
chmod +x gradlew      # once — makes the wrapper executable
./gradlew bootRun
```

The app is ready when the log shows `Started ThesisBackendApplication`.

---

## Check that it works

| Open | Expected |
|---|---|
| http://localhost:8080/actuator/health | `{"status":"UP"}` |
| http://localhost:8080/swagger-ui.html | Swagger UI |
| http://localhost:8080/v3/api-docs | OpenAPI JSON |

Or from the terminal:

```bash
curl http://localhost:8080/actuator/health
```

Stop the app with `Ctrl + C`.

---

## Everyday commands

Same on Windows (Git Bash) and macOS:

```bash
./gradlew bootRun       # run the app
./gradlew test          # run the tests
./gradlew clean build   # compile + test
./gradlew bootJar       # build build/libs/thesis-backend-0.0.1-SNAPSHOT.jar

# run the built jar
java -jar build/libs/thesis-backend-0.0.1-SNAPSHOT.jar
```

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `password authentication failed` | `DB_USERNAME` / `DB_PASSWORD` in `.env` are wrong |
| `database "thesis_db" does not exist` | Create it (step 2) |
| `Port 8080 already in use` | Add `SERVER_PORT=8081` to `.env` |
| `permission denied: ./gradlew` | Run `chmod +x gradlew` |
| `Cannot find a Java installation ... languageVersion=25` | JDK 25 is not installed (or on macOS, not linked — see step 1) |
| `app.jwt.secret must be at least 32 bytes` | Leave `JWT_SECRET` empty in dev, or use 32+ characters |
| `bash: syntax error near unexpected token '&'` | That's a PowerShell command — use the bash commands in this README |

---

## Project structure

```
src/main/java/com/thesis/backend
├── ThesisBackendApplication.java
├── common/                     shared building blocks, no business logic
│   ├── api/                    ApiResponse, ApiError, PageResponse
│   ├── entity/                 BaseEntity (UUID id, created_at, updated_at, version)
│   ├── exception/              ErrorCode, AppException, GlobalExceptionHandler
│   └── web/                    RequestIdFilter (X-Request-Id)
├── config/                     JPA auditing, OpenAPI, CORS
├── security/                   SecurityConfig, JwtConfig, TokenService, 401/403 handlers
└── modules/                    feature modules (one package per feature)

src/main/resources
├── application.yml             shared config (reads env variables)
├── application-dev.yml         local development
├── application-prod.yml        production (secrets from env, Swagger off)
└── db/migration/               Flyway scripts: V1__init.sql, V2__..., ...
```

### Adding a feature module

```
modules/<feature>/
├── controller/   @RestController under /api/v1/<feature> — thin, calls the service
├── service/      business logic, @Transactional
├── repository/   XxxRepository extends JpaRepository<Xxx, UUID>
├── entity/       @Entity Xxx extends BaseEntity
├── dto/          request/response records with validation annotations
└── mapper/       entity ⇄ DTO (entities never leave the service layer)
```

1. Add a Flyway migration `V<n>__create_<table>.sql` — Hibernate only *validates* the schema.
2. Write entity → repository → service → DTOs/mapper → controller.
3. Add error codes to `ErrorCode`; throw `AppException` or `ResourceNotFoundException`.
4. Routes under `/api/v1/auth/**` are public; everything else needs a Bearer token.
   Use `@PreAuthorize("hasRole('ADMIN')")` for role checks.

---

## Conventions

**Response format** — every endpoint returns the same envelope:

```json
{ "success": true, "data": { } }
```

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_FAILED",
    "message": "Request validation failed",
    "details": { "email": "must be a well-formed email address" },
    "requestId": "3f1c..."
  }
}
```

| Status | When |
|---|---|
| 400 | Validation failed / malformed body |
| 401 | Missing or invalid token |
| 403 | Authenticated but lacks the role |
| 404 | Resource not found |
| 409 | Conflict |
| 422 | Business rule violation |
| 500 | Unexpected error (details only in logs) |

**Naming**

| What | Style | Example |
|---|---|---|
| JSON fields | camelCase | `createdAt` |
| Tables | snake_case, plural | `users`, `order_items` |
| Columns | snake_case | `created_at` |
| Env variables | UPPER_SNAKE_CASE | `DB_PASSWORD` |
| REST paths | `/api/v1/<plural-noun>` | `/api/v1/users` |

**JWT** — `TokenService.issueAccessToken(subject, roles)` issues a token. The `roles` claim
(e.g. `["ADMIN"]`) becomes `ROLE_ADMIN`.

**Migrations** — never edit a migration that has already run; add a new one.

---

## Environment variables

Defined in `.env` (copy from [.env.example](.env.example)). `.env` is git-ignored.

| Variable | Default | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` or `prod` |
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/thesis_db` | JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `postgres` | Database password |
| `DB_POOL_SIZE` | `10` | Max DB connections |
| `JWT_SECRET` | dev-only fallback | Signing secret, 32+ characters — **required in prod** |
| `JWT_ISSUER` | `thesis-backend` | Token issuer |
| `JWT_ACCESS_TOKEN_TTL` | `PT1H` | Token lifetime (ISO-8601, e.g. `PT30M`) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Allowed frontend origins |

Generate a production JWT secret:

```bash
openssl rand -base64 48
```

---

## AI assistant policy

AI tools may **explore, explain, display example code (step by step, with the why), review
and run tests**. They may **not** create, edit or delete code — team members type every code
change themselves.

| Files | Can AI edit? |
|---|---|
| Documentation: `.md` / `.json` (README, `docs/`, API notes, Postman collections) | ✅ Yes |
| Java code and tests (`src/**`) | ❌ No |
| Gradle, `.yml`, `.properties`, SQL migrations, `.env` | ❌ No |
| AI rule & settings files (AGENTS.md, CLAUDE.md, GEMINI.md, `.claude/`, `.codex/`, `.agent/`, `.cursor/`, `.windsurf/`, `.github/`) | ❌ No |

| Tool | Rule file | Hard block? |
|---|---|---|
| All agents | [AGENTS.md](AGENTS.md) — the full rules | — |
| Claude Code | [CLAUDE.md](CLAUDE.md) + [.claude/settings.json](.claude/settings.json) | ✅ code & config paths denied; docs allowed |
| Codex | AGENTS.md + [.codex/config.toml](.codex/config.toml) | ✅ read-only sandbox (docs too) |
| Antigravity | [.agent/rules/](.agent/rules/) + AGENTS.md | instruction only |
| Gemini CLI | [GEMINI.md](GEMINI.md) | instruction only |
| Cursor | [.cursor/rules/](.cursor/rules/) | instruction only |
| GitHub Copilot | [.github/copilot-instructions.md](.github/copilot-instructions.md) | instruction only |
| Windsurf | [.windsurf/rules/](.windsurf/rules/) | instruction only |

**Team agreement:** don't override these settings locally (e.g. `.claude/settings.local.json`,
Codex `--sandbox` flags, or "auto-apply" modes). Only the project owner changes this policy.
To change it, edit `AGENTS.md` and copy the text to the other rule files.
