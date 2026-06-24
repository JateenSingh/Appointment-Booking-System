# Appointment Booking System

A production-grade, full-stack application that lets customers browse branches,
view real-time slot availability, book an appointment, and receive a
(simulated) booking confirmation. Customers can also look up and cancel an
existing booking using their reference.

- **Frontend:** Angular 19 (standalone components, signals, typed reactive forms)
- **Backend:** Spring Boot 3.3 / Java 21 (layered architecture, RFC 7807 errors, HATEOAS)
- **Database:** PostgreSQL 16 with Flyway migrations
- **Containerisation:** Docker & Docker Compose
- **Testing:** JUnit 5 + Mockito (backend), Karma + Jasmine (frontend)

---

## Table of contents

1. [Architecture](#architecture)
2. [Features](#features)
3. [Project structure](#project-structure)
4. [Prerequisites](#prerequisites)
5. [Quick start with Docker](#quick-start-with-docker)
6. [Local development](#local-development)
7. [REST API](#rest-api)
8. [Optimistic locking & concurrency](#optimistic-locking--concurrency)
9. [Testing](#testing)
10. [Configuration reference](#configuration-reference)
11. [CI/CD](#cicd)
12. [Architecture review](#architecture-review)

---

## Architecture

```mermaid
graph TD
    Browser[Customer browser]
    subgraph Frontend
        SPA[Angular 19 SPA]
        Nginx[nginx static + /api proxy]
    end
    subgraph Backend
        API[Spring Boot REST API]
        Domain[Domain / Service layer]
        Flyway[Flyway migrations]
    end
    DB[(PostgreSQL 16)]

    Browser --> Nginx
    Nginx --> SPA
    Nginx -->|/api proxy| API
    API --> Domain
    Domain --> DB
    Flyway --> DB
```

The system is split into three independently deployable containers (SPA, API,
database). In the containerised setup the browser only ever talks to nginx,
which serves the SPA and reverse-proxies `/api` to the backend — so the browser
makes same-origin requests and no CORS round-trips are required. For local
development the SPA talks directly to the backend on `localhost:8080`, and CORS
is enabled for the Angular dev server origin.

### Backend layering

```
web (controllers, DTOs, mappers, exception handling)
        │
service (business rules, slot maths, confirmation)
        │
repository (Spring Data JPA)
        │
domain (JPA entities with @Version optimistic locking)
```

Availability is **derived**, not stored: each branch advertises its operating
window and slot length, and the available slots for a date are computed as the
slot grid minus the appointments already booked for that day.

---

## Features

- Browse active branches with address, hours and slot length.
- Real-time slot availability for any future date.
- Book an appointment with client- and server-side validation.
- Receive a simulated confirmation with a unique booking reference (`ABS-XXXXXX`).
- Look up an appointment by reference and cancel it.
- Double-booking prevention via a database partial unique index.
- Optimistic locking on mutating operations (reschedule / cancel).
- Consistent, machine-readable error responses (RFC 7807 `application/problem+json`).
- Interactive API docs (Swagger UI / OpenAPI 3).
- Health probes and metrics via Spring Boot Actuator.

---

## Project structure

```
Appointment-Booking-System/
├── backend/                     # Spring Boot application
│   ├── src/main/java/com/acme/booking/
│   │   ├── config/              # CORS, OpenAPI
│   │   ├── domain/              # JPA entities + enums (@Version)
│   │   ├── repository/          # Spring Data JPA repositories
│   │   ├── service/             # Business logic, slot maths, confirmation
│   │   ├── web/                 # Controllers, DTOs, mappers
│   │   └── exception/           # Custom exceptions + global handler
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/        # Flyway V1 schema, V2 seed data
│   ├── src/test/                # JUnit + Mockito tests
│   ├── build.gradle
│   └── Dockerfile
├── frontend/                    # Angular application
│   ├── src/app/
│   │   ├── core/                # Models + HTTP services
│   │   └── features/            # branch-list, booking, confirmation, manage
│   ├── src/environments/        # dev & prod environment configs
│   ├── angular.json
│   ├── package.json
│   ├── nginx.conf
│   └── Dockerfile
├── docker-compose.yml
└── .github/workflows/ci.yml
```

---

## Prerequisites

| Tool                | Version | Needed for                          |
| ------------------- | ------- | ----------------------------------- |
| Docker & Compose    | latest  | Containerised run (recommended)     |
| Java                | 21      | Local backend development           |
| Node.js + npm       | 20+     | Local frontend development          |
| PostgreSQL          | 16      | Local backend without Docker        |

> The backend ships with a Gradle wrapper (`./gradlew`), so a local Gradle
> install is **not** required.

---

## Quick start with Docker

From the project root:

```bash
docker compose up --build
```

This builds and starts three containers:

| Service  | URL                                   | Notes                          |
| -------- | ------------------------------------- | ------------------------------ |
| frontend | http://localhost:8081                 | Angular SPA served by nginx    |
| backend  | http://localhost:8080                 | REST API                       |
| db       | localhost:5432                        | PostgreSQL 16 (user/pwd: `booking`) |

Useful endpoints once running:

- App: <http://localhost:8081>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI spec: <http://localhost:8080/v3/api-docs>
- Health: <http://localhost:8080/actuator/health>

Stop and remove everything (including the database volume):

```bash
docker compose down -v
```

---

## Local development

### Database

Either use the Dockerised database only:

```bash
docker compose up -d db
```

…or run your own PostgreSQL 16 and create a database/user named `booking`
(password `booking`). Override the connection via environment variables (see
[Configuration reference](#configuration-reference)).

### Backend

```bash
cd backend
./gradlew bootRun
```

Flyway applies the schema and seed data on startup. The API is available at
<http://localhost:8080>.

### Frontend

```bash
cd frontend
npm install
npm start
```

The dev server runs at <http://localhost:4200> and targets the backend at
`http://localhost:8080/api/v1` (see `src/environments/environment.development.ts`).

---

## REST API

Base path: `/api/v1`. All responses are JSON; errors use
`application/problem+json` (RFC 7807). Single-resource responses include HAL
`_links`.

### Branches

| Method | Path                                          | Description                         |
| ------ | --------------------------------------------- | ----------------------------------- |
| GET    | `/branches`                                   | List active branches                |
| GET    | `/branches/{branchId}`                        | Get a branch                        |
| GET    | `/branches/{branchId}/availability?date=YYYY-MM-DD` | Slot availability for a date  |

### Appointments

| Method | Path                                  | Description                                  |
| ------ | ------------------------------------- | -------------------------------------------- |
| POST   | `/appointments`                       | Book an appointment (returns `201 Created`)  |
| GET    | `/appointments/{id}`                  | Get an appointment by id                     |
| GET    | `/appointments/reference/{reference}` | Look up by booking reference                 |
| PUT    | `/appointments/{id}`                  | Reschedule (optimistic-locked)               |
| POST   | `/appointments/{id}/cancellation`     | Cancel (optimistic-locked)                   |

### Example: book an appointment

```bash
curl -X POST http://localhost:8080/api/v1/appointments \
  -H 'Content-Type: application/json' \
  -d '{
        "branchId": "11111111-1111-1111-1111-111111111111",
        "customerName": "Ada Lovelace",
        "customerEmail": "ada@example.com",
        "customerPhone": "+1 212 555 0100",
        "date": "2030-01-15",
        "startTime": "10:00",
        "notes": "First visit"
      }'
```

Response (`201 Created`):

```json
{
  "id": "…",
  "reference": "ABS-7F3K9Q",
  "branchId": "11111111-1111-1111-1111-111111111111",
  "branchName": "Downtown Branch",
  "date": "2030-01-15",
  "startTime": "10:00:00",
  "endTime": "10:30:00",
  "status": "CONFIRMED",
  "version": 0,
  "_links": { "self": { "href": "…/api/v1/appointments/…" } }
}
```

The simulated confirmation is emitted on the backend logs:

```
Simulated confirmation sent: reference=ABS-7F3K9Q, to=ada@example.com, branch=Downtown Branch, date=2030-01-15, time=10:00
```

### Example: cancel (optimistic locking)

```bash
curl -X POST http://localhost:8080/api/v1/appointments/{id}/cancellation \
  -H 'Content-Type: application/json' \
  -d '{ "expectedVersion": 0 }'
```

If `expectedVersion` does not match the persisted version (because someone else
modified the record first), the API responds `409 Conflict` with a
`concurrent-modification` problem document.

### Seeded branches

| Name             | Id                                     | Hours        | Slot   | Status   |
| ---------------- | -------------------------------------- | ------------ | ------ | -------- |
| Downtown Branch  | `11111111-1111-1111-1111-111111111111` | 09:00–17:00  | 30 min | ACTIVE   |
| Riverside Branch | `22222222-2222-2222-2222-222222222222` | 08:30–16:30  | 30 min | ACTIVE   |
| Uptown Branch    | `33333333-3333-3333-3333-333333333333` | 10:00–18:00  | 60 min | ACTIVE   |
| Airport Branch   | `44444444-4444-4444-4444-444444444444` | 07:00–21:00  | 30 min | INACTIVE |

---

## Optimistic locking & concurrency

The requirement to "accommodate optimistic locking" is addressed at two layers:

1. **Lost-update protection (optimistic locking).** Both `Branch` and
   `Appointment` carry a JPA `@Version` column. Mutating endpoints
   (reschedule, cancel) require the client to send the `expectedVersion` it last
   read. The service compares it and, together with Hibernate's version check on
   flush, rejects stale writes with `409 Conflict`. The Angular client surfaces
   this and refreshes to the latest state.

2. **Double-booking protection.** A PostgreSQL **partial unique index** on
   `(branch_id, appointment_date, start_time)` for non-cancelled rows guarantees
   that two customers cannot hold the same slot. If two bookings race, the second
   flush fails with a constraint violation that is translated to a friendly
   `409 Conflict`. Cancelled rows are excluded so a freed slot becomes bookable
   again.

---

## Testing

### Backend

```bash
cd backend
./gradlew test          # run unit + slice tests
./gradlew build         # compile, test, and assemble the jar
```

Coverage report (JaCoCo): `backend/build/reports/jacoco/test/html/index.html`.

Test suite highlights:

- `SlotServiceTest` — slot-grid generation and validation (pure unit tests).
- `AppointmentServiceTest` — booking rules, slot conflicts, optimistic-lock
  rejection, cancellation/reschedule state machine (Mockito).
- `AppointmentControllerTest` — `@WebMvcTest` covering 201/400/404/409 paths and
  the problem+json contract.
- `AppointmentRepositoryTest` — `@DataJpaTest` (H2) for queries and version
  increment behaviour.

### Frontend

```bash
cd frontend
npm test                # interactive watch mode
npm run test:ci         # headless (ChromeHeadlessCI) with coverage
```

Test suite highlights:

- `branch.service` / `appointment.service` — HTTP contracts via
  `HttpTestingController`, including HAL parsing.
- `api-error` — RFC 7807 message extraction.
- `branch-list.component` — success and error rendering.

> `npm run test:ci` uses a no-sandbox headless Chrome launcher suitable for CI
> and containers (see `karma.conf.js`).

---

## Configuration reference

The backend is configured via environment variables:

| Variable                     | Default                                       | Description                                  |
| ---------------------------- | --------------------------------------------- | -------------------------------------------- |
| `SPRING_DATASOURCE_URL`      | `jdbc:postgresql://localhost:5432/booking`    | JDBC URL                                     |
| `SPRING_DATASOURCE_USERNAME` | _local-dev default_ (see `.env.example`)      | DB username — set per environment            |
| `SPRING_DATASOURCE_PASSWORD` | _local-dev default_ (see `.env.example`)      | DB password — **inject via a secret manager** |
| `SERVER_PORT`                | `8080`                                        | HTTP port                                    |
| `APP_CORS_ALLOWED_ORIGINS`   | `http://localhost:4200,http://localhost:8081` | Comma-separated allowed origins              |

> Credential values are intentionally not printed here. The runnable local
> defaults live in `.env.example` and the backend's `application.yml` fallback;
> see [Security & secrets](#security--secrets) for how to override them.

Frontend API base URL is set per build configuration in
`src/environments/` (`/api/v1` for production behind nginx,
`http://localhost:8080/api/v1` for development).

### Security & secrets

- The credentials shipped in this repository (`booking` / `booking`) are
  **local-development defaults only**. They contain no real or sensitive
  data and exist solely so the stack runs with a single `docker compose up`.
- For Docker Compose, copy `.env.example` to `.env` and override the values;
  `.env` (and `*.pem`, `*.key`, `*.p12`, `*.keystore`) are git-ignored so real
  secrets are never committed.
- In staging/production, inject strong, unique credentials via your platform's
  secret manager (AWS Secrets Manager, GCP Secret Manager, HashiCorp Vault,
  Kubernetes Secrets, etc.) rather than environment defaults.
- Sample data uses reserved, non-identifying placeholders only:
  [`example.com`](https://datatracker.ietf.org/doc/html/rfc2606) email
  addresses, the reserved `555-01xx` phone-number range, and `acme.com` as a
  generic company placeholder.

---

## CI/CD

`.github/workflows/ci.yml` runs on every push/PR to `main`:

1. **Backend** — JDK 21, `./gradlew build` (compile + tests), uploads the test report.
2. **Frontend** — Node 20, production build + headless unit tests.
3. **Docker** — builds both container images to verify the Dockerfiles.

---

## Architecture review

A full architecture, design, and implementation audit — including end-to-end
verification results, requirements traceability, and an honest assessment of
strengths and weaknesses with a prioritised backlog — is captured in
[`docs/ARCHITECTURE_REVIEW.md`](docs/ARCHITECTURE_REVIEW.md).
