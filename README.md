# BitCollectorServer

Kotlin/Ktor REST API for the [BitCollector Android app](https://github.com/mati-tech/BitCollector). The service provides account registration and login, JWT authentication, and persistence for users, crypto positions, and position trade details.

> This repository documents the server implementation. It does not imply that a hosted instance is currently available.

## Features

- Account registration with BCrypt password hashing.
- Login that issues signed JWT bearer tokens.
- Authenticated position and position-detail routes.
- Repository/DAO separation backed by PostgreSQL and JetBrains Exposed.
- JSON request/response serialization with kotlinx.serialization.
- Docker image build support.
- H2 is included as a dependency for local/test use; the application database setup currently expects PostgreSQL.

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
| `GET/POST/PUT/DELETE` | `/positions...` | Bearer JWT | Manage user positions |
| `GET/POST/PUT/DELETE` | `/positionDetails...` | Bearer JWT | Manage buy/sell trade details |

The position route group includes lookup by user ID and position ID. The position-detail group includes lookup by position ID and detail ID. Check the route implementations under `src/main/kotlin/routing/` for the exact request models and supported operations.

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

The application intentionally requires these environment variables; do not put credentials in source files or commit them:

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
./gradlew run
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
./gradlew test
./gradlew build
./gradlew run
```

Build the Docker image:

```bash
docker build -t bitcollector-server .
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

## Related project

- [BitCollector Android app](https://github.com/mati-tech/BitCollector)

## Security

Never commit database credentials or JWT signing keys. Use high-entropy, environment-specific values and rotate any credential or signing key that has previously been committed to a repository. Rotating the JWT secret invalidates tokens signed with the previous key.
