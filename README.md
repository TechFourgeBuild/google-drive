# Google Drive Clone: Microservices Backend

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-Gateway_%7C_Eureka_%7C_OpenFeign-6DB33F?logo=spring&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-database_per_service-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

A file storage backend in the style of Google Drive, built as six Spring Boot microservices behind an API gateway. Users register, log in, organise files in nested folders, upload and download files, and search across everything they own. Admins can see and manage every user's data.

The project is built to show how the core pieces of a microservice system fit together: service discovery, a single secured entry point, stateless JWT authentication with refresh-token rotation, service-to-service calls, and circuit breakers that keep the system useful when a service goes down.

**Highlights**

- Six independent services, each with its own database (or storage) and its own Docker image
- JWT verified once at the gateway, with no call to the auth service on every request
- Refresh-token rotation with revocation on logout (`HttpOnly` cookie)
- Circuit breakers with fallbacks (Resilience4j), including partial search results when one service is down
- One command starts the whole backend with Docker Compose

> The React frontend lives in a separate repository: **[google-drive-frontend](https://github.com/TechFourgeBuild/google-drive-frontend)**.

| Resource | Link |
|---|---|
| Backend (this repository) | [github.com/TechFourgeBuild/google-drive](https://github.com/TechFourgeBuild/google-drive) |
| Frontend | [github.com/TechFourgeBuild/google-drive-frontend](https://github.com/TechFourgeBuild/google-drive-frontend) |
| Docker images | [hub.docker.com/u/iamaman143](https://hub.docker.com/u/iamaman143) |

---

## Table of contents

- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Security design](#security-design)
- [Resilience](#resilience)
- [Data and storage](#data-and-storage)
- [API reference](#api-reference)
- [Getting started](#getting-started)
- [Configuration reference](#configuration-reference)
- [Running without Docker](#running-without-docker)
- [Project structure](#project-structure)
- [Troubleshooting](#troubleshooting)
- [Scope and known limitations](#scope-and-known-limitations)
- [Possible next steps](#possible-next-steps)
- [Author](#author)

---

## Features

| Area | What it does |
|---|---|
| Accounts | Register, log in, log out, silent session renewal |
| Folders | Nested folders, rename, delete. Names are unique within a parent (case-insensitive) |
| Files | Upload (up to 100 MB), list, download, delete |
| Search | One query searches both files and folders the user owns |
| Roles | `USER` sees only their own data. `ADMIN` sees and manages everything |
| Resilience | If the file or folder service is down, the gateway answers with a clean fallback and search returns partial results |

---

## Architecture

```mermaid
flowchart LR
    UI["React frontend<br/>Vite, :5173"] -->|"HTTP + Bearer JWT"| GW

    subgraph docker["Docker Compose"]
        GW["API Gateway :8080<br/>JWT filter, circuit breakers"]
        AUTH["auth-service :8081"]
        FILE["file-service :8082"]
        FOLDER["folder-service :8083"]
        SEARCH["search-service :8084"]
        EUREKA["Eureka server :8761<br/>service discovery"]
        GW --> AUTH
        GW --> FILE
        GW --> FOLDER
        GW --> SEARCH
        SEARCH -->|OpenFeign| FILE
        SEARCH -->|OpenFeign| FOLDER
    end

    subgraph host["Host machine"]
        PG[("PostgreSQL<br/>auth_db, file_db, folder_db")]
        DISK[("File storage folder")]
    end

    AUTH --> PG
    FILE --> PG
    FOLDER --> PG
    FILE --> DISK
```

Every service registers with Eureka. The gateway and the search service find the other services by name instead of by address.

### Services

| Service | Port | Published to host | Responsibility |
|---|---|---|---|
| `eureka-server` | 8761 | Yes (dashboard) | Service registry |
| `api-gateway` | 8080 | Yes | Only entry point. Routing, JWT verification, circuit breakers |
| `auth-service` | 8081 | No | Registration, login, refresh tokens, logout |
| `file-service` | 8082 | No | File upload, download, delete, file search. Metadata in PostgreSQL, bytes on disk |
| `folder-service` | 8083 | No | Folder tree, rename, delete, folder search |
| `search-service` | 8084 | No | Combines file and folder search through OpenFeign. No database |

Only the gateway and the Eureka dashboard are reachable from the host. The other services trust the identity headers the gateway adds, so they must not be reachable directly (see [Security design](#security-design)).

### A request, end to end

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant G as API Gateway
    participant A as auth-service
    participant S as file / folder / search

    B->>G: POST /api/v1/auth/login
    G->>A: forward (public path)
    A-->>B: accessToken (JSON) + refreshToken (HttpOnly cookie)

    B->>G: GET /files (Bearer accessToken)
    G->>G: verify signature, expiry and type, drop client X-User-* headers
    G->>S: forward with X-User-Id and X-User-Role
    S-->>B: 200 (data for this user)

    Note over B,G: 15 minutes later the access token has expired
    B->>G: GET /files (expired token)
    G-->>B: 401
    B->>G: POST /api/v1/auth/refresh-token (cookie)
    G->>A: forward (public path)
    A-->>B: new accessToken + rotated refresh cookie
    B->>G: retry GET /files
    G->>S: forward
    S-->>B: 200
```

---

## Tech stack

| Layer | Technology |
|---|---|
| Language and framework | Java 21, Spring Boot 4.1 (Maven) |
| Gateway | Spring Cloud Gateway (WebFlux) |
| Service discovery | Netflix Eureka |
| Service-to-service calls | Spring Cloud OpenFeign with Spring Cloud LoadBalancer |
| Resilience | Resilience4j circuit breaker and time limiter |
| Security | Spring Security, JWT (HS256), BCrypt (cost 12) |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Monitoring | Spring Boot Actuator |
| Packaging | Docker (multi-stage builds, non-root user), Docker Compose |

---

## Security design

| Topic | How it works |
|---|---|
| Access token | JWT signed with HS256, valid for 15 minutes. Claims: `sub` (email), `userId`, `role`, `type=access` |
| Verification | Done once, at the gateway, using the shared secret. Nothing calls the auth service per request |
| Header spoofing | The gateway removes any `X-User-Id` and `X-User-Role` sent by the client, then sets them from the verified token |
| Internal services | file, folder and search services read the identity from those headers. For that reason their ports are not published |
| Refresh token | A JWT signed with its own secret (`JWT_REFRESH_SECRET`) and also stored in the database, so it can be revoked. Sent as an `HttpOnly`, `Secure`, `SameSite=None` cookie scoped to `/api/v1/auth`, valid for 30 days |
| Rotation | Every refresh issues a new token and marks the old one revoked. Tokens belong to a session family with an absolute expiry of 30 days from login |
| Logout | Revokes the refresh token in the database and clears the cookie |
| Passwords | BCrypt with cost 12 |
| Admin accounts | Registration accepts an optional `secretCode`. If it matches the secret in the server's `.env`, the user becomes `ADMIN`. The code is never stored |
| Authorization | `USER` can only reach their own files and folders (someone else's resource returns `404`). `ADMIN` can reach all |
| Frontend | Keeps the access token in memory only, never in local storage |

Public paths (no token needed): `register`, `login`, `refresh-token`, `logout`. Everything else requires `Authorization: Bearer <accessToken>`.

---

## Resilience

The gateway wraps the file, folder and search routes in a Resilience4j circuit breaker. The auth route has none, on purpose: if login is down there is nothing useful to fall back to.

| Setting | Value |
|---|---|
| Sliding window | last 10 calls |
| Minimum calls before judging | 5 |
| Failure rate to open | 50% |
| Time in OPEN state | 10 seconds |
| Trial calls in HALF-OPEN | 3 |
| Call timeout | 30 seconds |

When a breaker is open (or the service is down) the gateway forwards to `/fallback/{file|folder|search}` and returns a `503` with a JSON message instead of hanging.

The search service has its own breaker per Feign client, so file search and folder search fail independently:

| Situation | Result |
|---|---|
| Both services up | Files and folders returned |
| One service down or circuit open | `200` with the other side's results and `filesAvailable` or `foldersAvailable` set to `false` |
| Both down | `503` |

---

## Data and storage

| Service | Storage |
|---|---|
| auth-service | PostgreSQL `auth_db` (`users`, `refresh_token`) |
| file-service | PostgreSQL `file_db` for metadata. File bytes on disk under random UUID names, so two files with the same display name never collide |
| folder-service | PostgreSQL `folder_db`. Folders are rows in a parent/child tree, not directories on disk |
| search-service | None |

Hibernate creates the tables on first start. File content is kept out of the database because storing large binaries in PostgreSQL is inefficient.

---

## API reference

Base URL through the gateway: `http://localhost:8080`

### Auth

| Method | Path | Body | Response |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | `{ "name", "email", "password", "secretCode"? }` | `200` plain text message |
| `POST` | `/api/v1/auth/login` | `{ "email", "password" }` | `200` `{ "accessToken", "email", "name" }` and the refresh cookie |
| `POST` | `/api/v1/auth/refresh-token` | none (uses the cookie) | `200` `{ "accessToken" }` and a rotated cookie |
| `POST` | `/api/v1/auth/logout` | none (uses the cookie) | `200`, cookie cleared |

### Folders

| Method | Path | Notes |
|---|---|---|
| `POST` | `/folders` | `{ "name", "parentId"? }`. `201`. `409` if a sibling has the same name |
| `GET` | `/folders?parentId=` | List children. Omit `parentId` for the root |
| `GET` | `/folders/{id}` | One folder |
| `PUT` | `/folders/{id}` | `{ "name" }`. Rename |
| `DELETE` | `/folders/{id}` | `204`. `409` if it still has subfolders |
| `GET` | `/folders/search?q=` | Folder name search |

### Files

| Method | Path | Notes |
|---|---|---|
| `POST` | `/files` | `multipart/form-data` with `file` and optional `folderId`. `201`. Up to 100 MB |
| `GET` | `/files?folderId=` | List files. Omit `folderId` for the root |
| `GET` | `/files/{id}` | Metadata |
| `GET` | `/files/{id}/download` | File content as an attachment |
| `DELETE` | `/files/{id}` | `204` |
| `GET` | `/files/search?q=` | File name search |

### Search

| Method | Path | Response |
|---|---|---|
| `GET` | `/search?q=` | `{ "query", "files": [], "folders": [], "filesAvailable", "foldersAvailable" }`. `q` is required, 1 to 100 characters |

### Response shapes

```json
// File
{ "id": 10, "name": "report.pdf", "size": 1586884, "contentType": "application/pdf",
  "folderId": null, "ownerId": 6, "createdAt": "2026-12-16T06:43:36.156175Z" }

// Folder
{ "id": 4, "name": "docs", "parentId": null, "ownerId": 6, "createdAt": "2026-12-16T06:35:45.891236Z" }
```

### Errors

| Status | Meaning |
|---|---|
| `400` | Validation failure (for example an empty `q`) |
| `401` | Missing, invalid or expired token |
| `404` | Not found, or the resource belongs to someone else |
| `409` | Conflict (duplicate folder name, folder not empty) |
| `503` | Service unavailable (gateway fallback, or both search sources down) |

Application errors look like `{ "error": "message" }`. Framework validation errors use the standard Spring problem-details format.

---

## Getting started

The quickest way to run everything is Docker Compose with the published images.

### Prerequisites

| Requirement | Notes |
|---|---|
| Docker Desktop (or Docker Engine with Compose v2) | Give it **at least 4 GB of memory**: six JVMs run at once |
| PostgreSQL installed on the host | Containers connect to it through `host.docker.internal` |
| Git | To clone the repository |
| Node.js 20 or newer | Only for the frontend |

On Linux, `host.docker.internal` is not defined by default. Add this to every service that uses the database (auth, file, folder):

```yaml
    extra_hosts:
      - "host.docker.internal:host-gateway"
```

### 1. Clone the repository

```bash
git clone https://github.com/TechFourgeBuild/google-drive.git
cd google-drive
```

### 2. Create the environment files

Four services need secrets: `api-gateway`, `auth-service`, `file-service` and `folder-service`. Each has a `.env.example` next to its `pom.xml`. Copy it to `.env` and replace every `change-me`. Real `.env` files are git-ignored. Compose loads them through `env_file`.

```bash
cp api-gateway/apigateway/.env.example api-gateway/apigateway/.env
cp auth-service/authservice/.env.example auth-service/authservice/.env
cp file-service/fileservice/.env.example file-service/fileservice/.env
cp folder-service/folderservice/.env.example folder-service/folderservice/.env
```

| File | Variables |
|---|---|
| `api-gateway/apigateway/.env` | `JWT_ACCESS_SECRET` |
| `auth-service/authservice/.env` | `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_SECRET`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET` |
| `file-service/fileservice/.env` | `DB_USERNAME`, `DB_PASSWORD` |
| `folder-service/folderservice/.env` | `DB_USERNAME`, `DB_PASSWORD` |

Things to get right:

- `JWT_ACCESS_SECRET` must be **identical** in the gateway and the auth service. If it differs, every request is rejected with `401`.
- Use plain `KEY=value` lines: no spaces around `=` and no quotes.
- Generate each secret separately (it prints a random Base64 string):

  ```bash
  openssl rand -base64 48
  ```

- `DB_USERNAME` and `DB_PASSWORD` must match a role in your local PostgreSQL (see step 3).

`eureka-server` and `search-service` need no `.env`.

### 3. Prepare PostgreSQL

Create the three databases:

```sql
CREATE DATABASE auth_db;
CREATE DATABASE file_db;
CREATE DATABASE folder_db;
```

Let containers connect. Edit `postgresql.conf`:

```
listen_addresses = '*'
```

and add a rule to `pg_hba.conf`:

```
host    all    all    0.0.0.0/0    scram-sha-256
```

Then restart PostgreSQL.

> **Local development only.** `0.0.0.0/0` allows connections from any address. Keep PostgreSQL behind your firewall and never expose port 5432 to the internet. For anything beyond a laptop, narrow the address range to your Docker network.

The database user and password you put in the `.env` files must match a PostgreSQL role that can access these databases.

### 4. Choose where uploaded files are stored

`file-service` writes uploaded files to `/data/files` inside its container. The compose file maps that to a folder on your machine:

```yaml
  file-service:
    volumes:
      - "E:/googleDriveProject_FilesAurFolders:/data/files"
      #  ^ change this (your machine)          ^ keep this (inside the container)
```

> **If you have no `E:` drive, change the left side** to a folder that exists on your machine. Do not change the right side. Create the folder before you start the stack.

| Your system | Left side example |
|---|---|
| Windows with another drive | `"D:/drive-files:/data/files"` |
| macOS or Linux | `"./data/files:/data/files"` |
| Let Docker manage it | `"filedata:/data/files"`. The compose file already declares `filedata:` at the bottom. The files then live inside Docker's storage, not in a folder you can browse, and `docker compose down -v` deletes them |

On Linux, the folder must be writable by the container's non-root user.

### 5. Start the backend

Use the published images (fastest):

```bash
docker compose pull
docker compose up --no-build
```

Or build everything from source:

```bash
docker compose up --build
```

What the compose file defines:

| Service | Build context | Image | Env file | Published port |
|---|---|---|---|---|
| `eureka-server` | `./eureka-server/eurekaserver` | `iamaman143/eureka-server:latest` | none | 8761 |
| `auth-service` | `./auth-service/authservice` | `iamaman143/auth-service:latest` | `.env` | none |
| `file-service` | `./file-service/fileservice` | `iamaman143/file-service:latest` | `.env` | none |
| `folder-service` | `./folder-service/folderservice` | `iamaman143/folder-service:latest` | `.env` | none |
| `search-service` | `./search-service/searchservice` | `iamaman143/search-service:latest` | none | none |
| `api-gateway` | `./api-gateway/apigateway` | `iamaman143/api-gateway:latest` | `.env` | 8080 |

Every service has `depends_on: [eureka-server]`. That controls start order only, not readiness, so the others may log connection warnings for a few seconds while Eureka boots, then register by themselves.

The first start takes a few minutes. Check that everything registered at **http://localhost:8761**: you should see `API-GATEWAY`, `AUTH-SERVICE`, `FILE-SERVICE`, `FOLDER-SERVICE` and `SEARCH-SERVICE` as `UP`.

| What | URL |
|---|---|
| API gateway | http://localhost:8080 |
| Eureka dashboard | http://localhost:8761 |

Stop with `Ctrl + C`, or run `docker compose down` in another terminal. Your database and uploaded files live on the host, so they survive `down`.

### 6. Try it

```bash
# register
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Ada","email":"ada@example.com","password":"ChangeMe123"}'

# log in and copy the accessToken from the response
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ada@example.com","password":"ChangeMe123"}'

# create a folder
curl -X POST http://localhost:8080/folders \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Documents"}'

# upload a file
curl -X POST http://localhost:8080/files \
  -H "Authorization: Bearer <accessToken>" \
  -F "file=@./notes.txt"

# search
curl "http://localhost:8080/search?q=notes" -H "Authorization: Bearer <accessToken>"
```

To create an **admin**, add `"secretCode": "<ADMIN_SECRET from auth-service/authservice/.env>"` to the register request.

### 7. Run the frontend

The UI is in its own repository.

```bash
git clone https://github.com/TechFourgeBuild/google-drive-frontend.git
cd google-drive-frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The dev server forwards API calls to the gateway on `localhost:8080`. Use `localhost`, not an IP address: the refresh cookie is `Secure`, which browsers accept over plain HTTP only on `localhost`.

### Docker Hub images

| Service | Image |
|---|---|
| eureka-server | [`iamaman143/eureka-server`](https://hub.docker.com/r/iamaman143/eureka-server) |
| api-gateway | [`iamaman143/api-gateway`](https://hub.docker.com/r/iamaman143/api-gateway) |
| auth-service | [`iamaman143/auth-service`](https://hub.docker.com/r/iamaman143/auth-service) |
| file-service | [`iamaman143/file-service`](https://hub.docker.com/r/iamaman143/file-service) |
| folder-service | [`iamaman143/folder-service`](https://hub.docker.com/r/iamaman143/folder-service) |
| search-service | [`iamaman143/search-service`](https://hub.docker.com/r/iamaman143/search-service) |

Each image is built in two stages (Maven build, then a JRE-only runtime) and runs as a non-root user. Secrets are never baked into an image: `.env` files are excluded by `.dockerignore` and injected at runtime.

---

## Configuration reference

The `.env.example` file in each service is the source of truth. Variables:

| Variable | Used by | Purpose |
|---|---|---|
| `DB_USERNAME` | auth, file, folder | PostgreSQL user (the auth example defaults to `postgres`) |
| `DB_PASSWORD` | auth, file, folder | PostgreSQL password |
| `JWT_ACCESS_SECRET` | api-gateway, auth-service | Base64-encoded HS256 key (at least 32 bytes) for access tokens. The auth service signs with it and the gateway verifies with it, so both need the same value |
| `JWT_REFRESH_SECRET` | auth-service | Signing secret for refresh tokens |
| `ADMIN_SECRET` | auth-service | Registration code that creates an `ADMIN` account. Sent as `secretCode`, compared on the server and never stored |

`docker-compose.yml` overrides these per container, so no `.env` edits are needed for networking:

| Override | Value |
|---|---|
| `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` (all services except Eureka) | `http://eureka-server:8761/eureka/` |
| `SPRING_DATASOURCE_URL` (auth, file, folder) | `jdbc:postgresql://host.docker.internal:5432/<database>` |
| `APP_STORAGE_PATH` (file-service) | `/data/files` |

---

## Running without Docker

You need Java 21, Maven and a local PostgreSQL with the three databases. Create the `.env` files as above, then start the services from your IDE or with `./mvnw spring-boot:run` **in this order**:

1. `eureka-server`
2. `api-gateway`, `auth-service`, `file-service`, `folder-service`, `search-service`

By default the services expect Eureka at `http://localhost:8761/eureka/` and PostgreSQL at `localhost:5432`. For local runs, set `app.storage.path` (or `STORAGE_PATH`) to a folder that exists on your machine.

---

## Project structure

```
google-drive/
├── api-gateway/apigateway/        Spring Cloud Gateway, JWT filter, circuit breakers
├── auth-service/authservice/      Users, JWT, refresh tokens
├── eureka-server/eurekaserver/    Service registry
├── file-service/fileservice/      File metadata and storage
├── folder-service/folderservice/  Folder tree
├── search-service/searchservice/  Aggregated search over Feign
├── docker-compose.yml
├── .gitignore
└── README.md
```

Each service folder contains `pom.xml`, `src/`, a `Dockerfile` and a `.dockerignore`. The four services that need secrets also have `.env.example`.

---

## Troubleshooting

| Problem | Likely cause and fix |
|---|---|
| `http://localhost:8761` shows `ERR_CONNECTION_RESET` while containers are `Up` (Windows) | Port forwarding between Windows and WSL got stuck. Stop Docker Desktop, run `wsl --shutdown`, start Docker Desktop and run `docker compose up` again. To tell this apart from an app problem, call Eureka from inside the network: `docker run --rm --network container:<eureka-container> curlimages/curl -i http://localhost:8761` |
| Upload succeeds but the file is not in your folder | The file went to a Docker-managed volume. Check that the `file-service` volume is a bind mount to your folder and that the right side is `/data/files` |
| A service cannot connect to PostgreSQL | Check `listen_addresses` and the `pg_hba.conf` rule, restart PostgreSQL, and confirm the database user and password in `.env`. On Linux, add the `extra_hosts` entry |
| `Read timed out` from Eureka replication in the logs | A standalone Eureka server tries to register with itself. In `eureka-server`'s `application.properties` set `eureka.client.register-with-eureka=false` and `eureka.client.fetch-registry=false`, then rebuild the image |
| Login works but you are logged out after a reload | The refresh cookie is `Secure`. Open the app on `http://localhost:5173`, not on an IP address |
| Bind-mount paths turn into odd Windows paths in Git Bash | Prefix the command with `MSYS_NO_PATHCONV=1` |
| `docker compose` complains about a missing `.env` | Create the `.env` files from the `.env.example` files (step 2) |
| Port 8080 or 8761 already in use | Stop services started from your IDE before using Docker |
| Eureka `Connection refused` warnings in the first seconds | Normal. Services start right after the Eureka container, before it is ready, and register once it is up (usually within about 30 seconds) |
| First start is slow | Six JVMs start at once. Wait a few minutes. If it stays slow, check memory with `docker stats --no-stream` |

---

## Scope and known limitations

This project deliberately stays small: it focuses on microservice fundamentals rather than product breadth.

| Not included | Notes |
|---|---|
| Automated tests, CI/CD | The services were verified manually (see below) |
| Message queue (Kafka or RabbitMQ) | All communication is synchronous |
| Online deployment | Six JVMs are too heavy for free hosting tiers, so the project is meant to run locally with Docker |
| File rename | The file service has no rename endpoint |
| Pagination | Lists return all matches |

Known gaps:

- Deleting a folder checks for subfolders but not for files inside it, so those files become unreachable.
- Uploading with a `folderId` does not check that the folder exists.
- `refresh-token` returns an error status other than `401` when the cookie is missing. The frontend treats any failure as "signed out".

### What was verified

| Scenario | Result |
|---|---|
| Header spoofing (valid user token plus fake `X-User-Role: ADMIN`) | Fake headers are discarded by the gateway |
| `USER` versus `ADMIN` visibility | Users see only their own data. Admins see all |
| Token expiry after 15 minutes | `401`, then one `refresh-token` call, then the request succeeds on retry |
| Logout | Cookie cleared, refresh token marked revoked in the database, reload stays signed out |
| Circuit breaker | Closed, open, half-open and back to closed observed after stopping and restarting a service |
| Search with one service down | Partial result with the availability flag set to `false` |
| Docker Compose run | Register, login, folders, upload, download and search work end to end |

---

## Possible next steps

- Add a file rename endpoint with a duplicate-name check, like folders
- Check for files inside a folder before deleting it, and validate `folderId` on upload
- Pagination for lists and search
- OpenAPI documentation (Swagger UI)
- Integration tests and a CI pipeline

---

## Author

Built by **Aman** as a hands-on microservices project: [github.com/TechFourgeBuild](https://github.com/TechFourgeBuild)
