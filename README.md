# BitCollectorServer

Kotlin/Ktor REST API for the [BitCollector Android app](https://github.com/mati-tech/BitCollector). The service provides account registration and login, JWT authentication, and persistence for users, crypto positions, and position trade details.

> This repository documents the server implementation. It does not imply that a hosted instance is currently available.

## Features

- Account registration with BCrypt password hashing.
- Login that verifies the submitted password and issues a signed JWT bearer token.
- JWT-protected position and position-detail routes.
- Admin-only user-management routes with password-hash-safe response models.
- Repository/DAO separation backed by PostgreSQL and JetBrains Exposed.
- JSON request/response serialization with kotlinx.serialization.
- Docker image build support.
- H2 is included as a dependency for local/test use; the application database setup expects PostgreSQL by default.

## Technology

- Kotlin/JVM
- Ktor 3
- PostgreSQL
- JetBrains Exposed
- Auth0 java-jwt
- BCrypt via Spring Security Crypto
- Gradle

## API overview

The server listens on port `8080` by default. The port can be changed with `PORT`.

| Method | Path | Authentication | Purpose |
|---|---|---|---|
| `POST` | `/register` | No | Register an account |
| `POST` | `/login` | No | Validate credentials and return a JWT |
| `GET/POST/PUT/DELETE` | `/positions...` | Bearer JWT | Manage positions |
| `GET/POST/PUT/DELETE` | `/positionDetails...` | Bearer JWT | Manage buy/sell trade details |
| `GET/PUT/DELETE` | `/users...` | Admin JWT | Manage user records |

The position routes are protected by JWT authentication, but currently do not verify that the authenticated user owns the requested position or position detail. See [docs/security-review.md](docs/security-review.md) before exposing the API.

### Authentication

After a successful login, send the returned token on protected requests:

```http
Authorization: Bearer <token>
```

## Requirements

- JDK 17
- Docker Engine and Docker Compose (optional, for container builds)
- A PostgreSQL database

## Configuration

The application requires these environment variables; do not put credentials in source files or commit them:

| Variable | Required | Description |
|---|---:|---|
| `PORT` | No | HTTP port; defaults to `8080` |
| `DATABASE_URL` | Yes | JDBC URL, for example `jdbc:postgresql://localhost:5432/bitcollector?sslmode=require` |
| `DATABASE_USER` | Yes | PostgreSQL username |
| `DATABASE_PASSWORD` | Yes | PostgreSQL password |
| `JWT_SECRET` | Yes | Random signing secret with at least 32 characters |

For local development, export the variables in your shell or use a local, untracked environment file. Do not commit real values.

Example (replace placeholders with values from your own local database):

```bash
export DATABASE_URL="jdbc:postgresql://localhost:5432/bitcollector"
export DATABASE_USER="bitcollector"
export DATABASE_PASSWORD="<local-database-password>"
export JWT_SECRET="<random-secret-at-least-32-characters>"
bash ./gradlew run
```

## Run with Docker Compose

Set the four required values in your shell, then run:

```bash
export DATABASE_URL="jdbc:postgresql://host.docker.internal:5432/bitcollector"
export DATABASE_USER="bitcollector"
export DATABASE_PASSWORD="<local-database-password>"
export JWT_SECRET="<random-secret-at-least-32-characters>"
docker compose up --build
```

On Linux, configure the database host/network so the container can reach PostgreSQL; `host.docker.internal` may require an explicit host-gateway mapping.

## Build and test

```bash
bash ./gradlew test
bash ./gradlew build
bash ./gradlew run
```

## Project structure

```text
src/main/kotlin/
├── Application.kt
├── Databases.kt
├── Routing.kt
├── dao/          # Data access interfaces/implementations
├── db/           # Exposed table definitions
├── model/        # API and persistence models
├── respos/       # Repository abstractions and implementations
├── routing/      # User, position and position-detail endpoints
└── utils/        # JWT and serialization helpers
src/main/resources/
├── application.yaml
└── static/
```

## Security

Never commit database credentials or JWT signing keys. The previous database credential and JWT key were committed in repository history; rotate both with their respective providers. Removing them from the current branch does not invalidate historical copies. Rotating the JWT secret invalidates tokens signed with the previous key.

User-management endpoints are admin-only and omit password hashes from responses. However, the position and position-detail route groups currently authenticate callers without enforcing per-user ownership. Do not expose this API to the public internet or treat it as production-ready until ownership checks are implemented and tested. See [docs/security-review.md](docs/security-review.md).
