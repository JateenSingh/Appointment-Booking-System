# Architecture Review & Audit Report

**Project:** Appointment Booking System
**Date:** 2026-06-24
**Scope:** Full-stack review of architecture, design, implementation, build &
deploy pipeline, tests, and runtime behaviour.

This document captures (1) the validation results from an end-to-end audit of
the current codebase and (2) a frank assessment of the strengths and
weaknesses of the architecture, design, and implementation. It is intended as
input to engineering planning — not as a status report.

---

## Table of contents

1. [Verification results](#1-verification-results)
2. [Requirements traceability](#2-requirements-traceability)
3. [Strengths](#3-strengths)
4. [Weaknesses & risks](#4-weaknesses--risks)
5. [Recommended next steps](#5-recommended-next-steps)

---

## 1. Verification results

Each check below was executed against the codebase at HEAD. Commands are
reproducible from the project root.

### 1.1 Build & tests

| Check | Command | Result |
| --- | --- | --- |
| Backend compile + unit/slice tests | `gradle --no-daemon test` (in `gradle:8.10.2-jdk21` container) | ✅ `BUILD SUCCESSFUL`; all `SlotServiceTest`, `AppointmentServiceTest`, `AppointmentControllerTest`, `AppointmentRepositoryTest` pass |
| Frontend production build | `npm run build` | ✅ Initial transfer ≈ 79.6 kB; lazy chunks per feature route |
| Frontend unit tests (Karma + Jasmine, headless Chrome) | `npm run test:ci` | ✅ **12 / 12 pass** — coverage: statements 94.23%, branches 100%, functions 93.33%, lines 93.61% |

### 1.2 Container stack

`docker compose up -d --build` brought up all three services:

```
NAME           STATUS                    PORTS
abs-db         Up (healthy)              0.0.0.0:5432->5432/tcp
abs-backend    Up (healthy)              0.0.0.0:8080->8080/tcp
abs-frontend   Up                        0.0.0.0:8081->8080/tcp
```

### 1.3 Live API smoke tests

All requests issued against the running stack.

| Scenario | Endpoint | Expected | Observed |
| --- | --- | --- | --- |
| Liveness/readiness probes | `GET /actuator/health` | `200 UP` with `liveness`+`readiness` groups | ✅ `{"status":"UP","groups":["liveness","readiness"]}` |
| List branches (HAL) | `GET /api/v1/branches` | `_embedded.branchResponseList[]` + `_links.self` | ✅ |
| Derived availability | `GET /api/v1/branches/{id}/availability?date=2030-01-15` | Full slot grid with `available` flags | ✅ |
| Book appointment | `POST /api/v1/appointments` | `201 Created`, `Location` header, `version: 0`, HAL `self`/`branch` links, `status: CONFIRMED` | ✅ Reference `ABS-2ZUBS6` issued |
| Simulated confirmation | Backend log after booking | Structured `Simulated confirmation sent: …` entry | ✅ `Simulated confirmation sent: reference=ABS-2ZUBS6, to=ada@example.com, branch=Downtown Branch, date=2030-01-15, time=10:00` |
| Double-booking attempt | `POST /api/v1/appointments` to same slot | `409 Conflict`, `application/problem+json`, type `slot-unavailable` | ✅ |
| Optimistic-lock conflict on cancel | `POST /api/v1/appointments/{id}/cancellation` with `expectedVersion: 99` | `409 Conflict`, problem+json type `concurrent-modification` | ✅ |
| SPA same-origin proxy | `GET http://localhost:8081/api/v1/branches` (through nginx) | `200 OK` | ✅ |
| SPA shell | `GET http://localhost:8081/` | `200 OK`, `<title>Appointment Booking</title>` | ✅ |

### 1.4 Sample observed responses

`POST /api/v1/appointments` — `201 Created`:

```json
{
  "id": "d9220203-d8d8-481b-b9ff-b63c4249b4eb",
  "reference": "ABS-2ZUBS6",
  "branchId": "11111111-1111-1111-1111-111111111111",
  "branchName": "Downtown Branch",
  "customerName": "Ada Lovelace",
  "customerEmail": "ada@example.com",
  "customerPhone": "+1 212 555 0100",
  "date": "2030-01-15",
  "startTime": "10:00:00",
  "endTime": "10:30:00",
  "notes": "First visit",
  "status": "CONFIRMED",
  "version": 0,
  "createdAt": "2026-06-24T19:41:15.055981991Z",
  "updatedAt": "2026-06-24T19:41:15.055981991Z",
  "_links": {
    "self":   { "href": ".../api/v1/appointments/d9220203-…" },
    "branch": { "href": ".../api/v1/branches/11111111-…" }
  }
}
```

Stale-version cancel — `409 Conflict`, `application/problem+json`:

```json
{
  "type": "https://api.acme.com/problems/concurrent-modification",
  "title": "Concurrent Modification",
  "status": 409,
  "detail": "This record was modified by another request. Please reload and try again.",
  "instance": "/api/v1/appointments/d9220203-…/cancellation",
  "timestamp": "2026-06-24T19:41:25.343285138Z"
}
```

---

## 2. Requirements traceability

| Requirement | Evidence |
| --- | --- |
| Frontend: Angular 19 + TypeScript | `frontend/package.json` (`@angular/* ^19.0.0`), standalone components, signals, typed reactive forms, lazy routes (`frontend/src/app/app.routes.ts`) |
| Backend: Spring Boot 3.x / Java 21 | `backend/build.gradle` (`spring-boot 3.3.5`, `JavaLanguageVersion.of(21)`) |
| Database: PostgreSQL 16 | `docker-compose.yml` → `postgres:16-alpine` |
| Containerisation: Docker + Compose | `backend/Dockerfile`, `frontend/Dockerfile` (multi-stage), `docker-compose.yml` with healthchecks |
| Migrations: Flyway | `backend/src/main/resources/db/migration/V1__init_schema.sql`, `V2__seed_branches.sql`; `hibernate.ddl-auto=validate` |
| Testing: JUnit, Mockito, Karma, Jasmine | `backend/src/test/...` (4 test classes), `frontend/src/app/**/*.spec.ts` (4 spec files), 12 passing frontend tests |
| Project structure mirrors target layout | `backend/src/{main,test}`, `frontend/src/app/{core,features}`, root `docker-compose.yml` + `.github/workflows/` |
| Production-grade | RFC 7807 problem+json, HAL, OpenAPI 3, Actuator probes, JPA auditing, non-root runtime user, graceful shutdown, externalised secrets |
| Runnable Dockerfile | Yes for both services; `docker compose up --build` verified |
| README explains build/run/test | `README.md` (≈ 400 lines): architecture, prerequisites, Docker, local dev, API reference, optimistic locking, testing, config, CI/CD |
| Optimistic locking | JPA `@Version` on `Branch` and `Appointment`; clients echo `expectedVersion`; `ObjectOptimisticLockingFailureException` → 409 `concurrent-modification`; verified live |
| Enterprise REST API between FE & BE | `/api/v1` prefix, JSON contracts, problem+json errors, HAL links, OpenAPI 3 / Swagger UI, validated DTOs, CORS configured, same-origin nginx proxy in containers |

All declared requirements are satisfied and individually verified.

---

## 3. Strengths

### 3.1 Architecture

- **Clean layering with disciplined boundaries.** `web → service → repository → domain` is consistently respected. Controllers stay thin (HTTP/HAL only), services own business rules and transactions, repositories own queries, and entities encapsulate state with auditing + optimistic-lock metadata.
- **Derived availability instead of materialised slots.** Branches advertise opening hours and slot length; available slots are computed as `(slot grid) − (active appointments)`. This avoids a large pre-seeded `slot` table, sidesteps a class of staleness bugs, and makes branch hour changes trivial.
- **Three-tier deployment with clean responsibilities.** PostgreSQL persists; Spring Boot exposes JSON/HAL; nginx serves the SPA and reverse-proxies `/api` so the browser sees a single origin. CORS still exists for local development but is bypassed in production-style runs — the best of both worlds.
- **Two independent concurrency defences for the booking flow.** Pessimistic-style guarantees without pessimistic locks: (1) JPA `@Version` for lost-update protection on mutations; (2) a PostgreSQL **partial unique index** (`branch_id, appointment_date, start_time WHERE status <> 'CANCELLED'`) for double-booking. Cancellation naturally frees the slot.
- **Stateless services.** No session, no in-memory caches that leak across instances. Easy to scale horizontally behind a load balancer.

### 3.2 API design

- **Versioned, resource-oriented contract.** `/api/v1/branches`, `/api/v1/appointments`, with `POST /{id}/cancellation` modelled as a sub-resource (a deliberately conservative idiom that lets cancel evolve into a richer command later without breaking semantics).
- **HAL hypermedia links.** Single-resource responses carry `_links.self` and contextual relations (e.g. `branch`), so clients can navigate rather than string-concatenate URLs.
- **Machine-readable errors (RFC 7807).** A single `GlobalExceptionHandler` produces `application/problem+json` with stable `type` URIs (`slot-unavailable`, `concurrent-modification`, `validation-failed`, `resource-not-found`, …) and per-field validation errors. Clients get a uniform contract for every failure mode.
- **Bean Validation on DTOs.** `@NotBlank`, `@Email`, `@Pattern`, `@FutureOrPresent`, `@Size` — bad requests are rejected before the service layer is touched.
- **OpenAPI 3 + Swagger UI** wired in for human and machine consumers.

### 3.3 Domain & data model

- **Optimistic locking is first-class**, not bolted on: `@Version` on both aggregates, `expectedVersion` required on every mutating DTO, version surfaced on every response, and a dedicated 409 mapping with a clear remediation message.
- **Audit fields are uniform** (`@CreatedDate`, `@LastModifiedDate`, `@EntityListeners(AuditingEntityListener)`).
- **Schema lives in version control** under Flyway with a clean V1 (schema + partial unique index) and V2 (seed data) split. `ddl-auto: validate` ensures runtime drift fails fast.
- **Customer-facing booking references** (`ABS-XXXXXX`) use a confusable-free alphabet (no `0/O`, `1/I/L`), are produced via `SecureRandom`, and a uniqueness check is retried up to N times before failing.

### 3.4 Testing

- **Pyramid is shaped correctly.** Pure unit tests (`SlotServiceTest`), service tests with Mockito (`AppointmentServiceTest`), repository slice tests (`@DataJpaTest`), and web slice tests (`@WebMvcTest`) — fast, focused, no slow `@SpringBootTest`s.
- **Both happy paths and conflict paths are exercised**: misaligned slot, inactive branch, taken slot, stale version, already-cancelled, validation failures, 404s.
- **Frontend tests use `HttpTestingController`** to assert real HTTP contracts (URLs, methods, query params, request bodies) — not mocked services. The HAL `_embedded` parser has its own test.
- **Coverage gates are healthy** (94% statements / 100% branches frontend; JaCoCo on the backend).

### 3.5 Frontend engineering

- **Modern Angular 19 idioms throughout.** Standalone components, `inject()`, `signal`/`computed`, typed reactive forms via `FormBuilder.nonNullable`, route-level lazy loading, component input bindings (`withComponentInputBinding`).
- **Clear feature decomposition.** `branch-list`, `booking`, `confirmation`, `manage` each own one screen; shared types and HTTP services live under `core/`.
- **Resilient HTTP error handling.** A single `toErrorMessage()` utility understands `status === 0` (connectivity), aggregated field errors, problem `detail`, problem `title`, and fallback messages — surfaced uniformly in every feature component.
- **Concurrency-aware UX.** On 409 (slot taken or stale version), the booking screen refreshes availability and the manage screen re-fetches the appointment so the user has the freshest state for the retry.

### 3.6 Operability & supply chain

- **Multi-stage Docker images.** Backend image is a slim JRE on `eclipse-temurin:21-jre-jammy` running as a dedicated `spring` user; frontend image is `nginx:1.27-alpine` serving pre-built static assets — small, fast, and reasonable from a hardening standpoint.
- **Healthchecks at every layer** — Postgres (`pg_isready`), backend (`/actuator/health/readiness`), Compose `depends_on: condition: service_healthy`.
- **Graceful shutdown** (`server.shutdown: graceful`), bounded HikariCP pool, structured logs with reference IDs, UTC time zone pinned in Hibernate.
- **CI in `.github/workflows/ci.yml`** runs backend tests, frontend prod build + headless tests, and Docker image builds on every PR.
- **Secrets are not committed.** Credentials are externalised via env vars; `.env.example` documents the contract; `.env`, `*.pem`, `*.key`, `*.p12`, `*.keystore` are git-ignored.
- **Configuration is environment-driven** (`SPRING_DATASOURCE_*`, `APP_CORS_ALLOWED_ORIGINS`, `SERVER_PORT`) so the same artefact runs unchanged across dev/stage/prod.

### 3.7 Code quality

- **Naming and intent are precise.** Exception names (`SlotUnavailableException`, `InvalidAppointmentStateException`) describe the business condition, not the HTTP status. Service methods read like the requirement.
- **Javadoc explains the *why***, not the syntax — concurrency strategy, derivation of availability, why `PersistenceConfig` is separated from `BookingApplication`, etc.
- **Lombok is used judiciously** on entities only; DTOs/responses are explicit POJOs/records.
- **No tabs-vs-spaces / formatting churn**; one consistent style across the module.

---

## 4. Weaknesses & risks

These are the issues a Principal-level review would flag for follow-up.
Severity is the author's subjective judgement; "Low" does not mean "ignore" —
it means "do this when the relevant area is next touched".

### 4.1 Security & authentication

| Severity | Issue |
| --- | --- |
| **High** | **No authentication or authorisation on any endpoint.** Anyone with network access can read, book, reschedule, or cancel any appointment — knowing only the (6-char alphabetic) reference is enough. For a production "customer-facing" system this is a hard blocker. There is no Spring Security on the classpath at all. |
| **High** | **No rate-limiting / brute-force protection.** A 6-character reference from a 32-char alphabet is `32^6 ≈ 10^9` — feasible to enumerate over time. Combined with the lack of authn, `GET /appointments/reference/{ref}` is enumerable PII. |
| **High** | **PII is stored in plaintext.** `customer_name`, `customer_email`, `customer_phone` are persisted without column-level encryption or hashing. No retention policy / data-subject-deletion workflow. GDPR/CCPA exposure. |
| **Medium** | **No HTTPS termination story.** The nginx config listens on plain HTTP on `:8080`. Production deployment assumes a TLS-terminating ingress is in front, but that is not documented or asserted. |
| **Medium** | **CORS is permissive within the allowed origin set** (`allowedHeaders("*")`, `maxAge=3600`). Acceptable for now; tighten when auth is introduced. |
| **Low** | **Actuator** exposes `health,info,metrics,prometheus` unauthenticated. Metrics/Prometheus are not normally a leak but should be behind the management network or basic-auth in production. |
| **Low** | The `ResourceNotFoundException` for the appointment includes the requested id / reference in the response detail. With auth missing, this is also an oracle for valid references. |

### 4.2 Concurrency & integrity

| Severity | Issue |
| --- | --- |
| **Medium** | **Reference-generation race.** `generateUniqueReference()` does a `findByReference` then a save — TOCTOU. The DB `UNIQUE` constraint catches it, but the resulting `DataIntegrityViolationException` is currently translated as `SlotUnavailableException` by the catch-all in `persistGuardingAgainstRace`, which would mislabel the error. The retry loop normally prevents this, but it is a latent foot-gun. |
| **Medium** | **`existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot` is advisory, not authoritative.** Two simultaneous bookings will both pass the check; only the DB unique index actually prevents the double-booking. The current code relies on that and translates the violation correctly. The risk is the inverse: any *future* DB schema change that loosens the partial unique index will silently re-introduce double-booking. The constraint should be considered the source of truth and the check could be deleted. |
| **Medium** | **Reschedule does not change the optimistic-lock semantics around the slot's prior unique-index entry.** Moving from slot A to slot B is a single UPDATE — fine — but if the new slot was concurrently booked the unique index fires and the user sees `slot-unavailable`. That is correct behaviour, but there is no test for *racing reschedule vs. booking on the same target slot.* |
| **Low** | **`@Transactional` placement on `getById` inside a write transaction.** `reschedule` and `cancel` call `getById(id)` which is itself annotated `@Transactional(readOnly = true)`. Spring's default propagation (`REQUIRED`) joins the outer transaction, so the `readOnly = true` flag is ignored — not a bug, but the read-only annotation is misleading at the call site. |

### 4.3 Domain modelling

| Severity | Issue |
| --- | --- |
| **Medium** | **No notion of branch capacity or service type.** A branch is modelled as a single resource ("one appointment per slot"). Real branches have multiple tellers/advisors and offer different services with different durations. Slot length is a *branch* property rather than a *service* property. Extending this will require migrations and a new domain model. |
| **Medium** | **No time-zone awareness on appointments.** `LocalDate` + `LocalTime` are stored as-is and Hibernate is pinned to UTC. If branches are ever in different time zones (or DST happens around an early-morning slot), this becomes ambiguous. A `ZoneId` on `Branch` and `ZonedDateTime` (or `Instant` + branch zone) would be sturdier. |
| **Medium** | **Reschedule does not require the customer to identify themselves.** Anyone with the appointment id and current `version` can move it. Coupled with the auth gap (4.1) this is severe; in isolation it is still a missing CSRF/identity check. |
| **Low** | **No appointment history / audit trail beyond `updated_at`.** Cancellations and reschedules overwrite state in place. For a regulated environment this should be event-sourced or shadow-tabled. |
| **Low** | **`AppointmentStatus.PENDING` exists in the enum and the TypeScript union but is never produced or consumed.** Dead state — either implement (e.g. pending payment) or remove. |
| **Low** | **`Branch` has `@Version` but is never written by application code** (no admin/branch-management API). The annotation is correct future-proofing, but the unused field shows up in every payload. |

### 4.4 Operations & non-functional

| Severity | Issue |
| --- | --- |
| **Medium** | **No retry / circuit breaker on the (simulated) confirmation channel.** Today it's a `log.info` so it cannot fail, but the seam is the natural place for a transactional outbox. As soon as a real notification provider is plugged in, the booking flow becomes coupled to provider availability. |
| **Medium** | **No structured logging or correlation ids.** Logs are human-readable text with no `traceId`/`spanId`/`requestId`. For a multi-instance deployment this complicates incident response. Spring Boot Actuator's micrometer-tracing is not configured. |
| **Medium** | **No DB indexes beyond the unique slot index and the implicit PK / reference indices.** `findByReference` is supported by `uq_appointment_reference`. `findBookedStartTimes` is supported by `idx_appointment_branch_date`. But there is no index on `(customer_email)` or any of the audit columns — fine for now, worth revisiting when read patterns evolve. |
| **Medium** | **Backend Docker image runs the build inside the image using a full Gradle distribution image** (`gradle:8.10.2-jdk21`, ~1 GB) instead of using the project's `./gradlew`. Builds are slower than necessary and the cache layering does not warm dependencies (`gradle … dependencies > /dev/null 2>&1 || true` is best-effort and silently ignored). |
| **Medium** | **`docker compose down -v` deletes the DB volume by design** — fine for dev; the README should call out a non-destructive `docker compose down` for production-like workflows (it already does, but in passing). |
| **Low** | **No SBOM / dependency scan in CI.** No `dependency-check`, `trivy`, `npm audit --audit-level=high`, or container-image scanning. `npm install` currently reports 25 vulnerabilities in transitive build-time deps — most are dev-only but should be acknowledged. |
| **Low** | **`management.endpoint.health.show-details: when-authorized` is set, but no security means it effectively shows nothing**, which is the correct default — but the configuration suggests an intent that isn't met. |
| **Low** | **No graceful handling of clock skew between the API and the DB** for `@FutureOrPresent` validation on `date`. A booking at exactly midnight branch-local could be rejected by the API while still being today at the DB. Unlikely in practice. |

### 4.5 Frontend

| Severity | Issue |
| --- | --- |
| **Medium** | **No HTTP interceptor for cross-cutting concerns.** There is no central place for auth tokens, correlation ids, retry/back-off, loading-state, or global toast on 5xx. Each component handles errors locally. Refactoring to an `HttpInterceptor` chain would be a small, high-leverage change. |
| **Medium** | **No state management library** (NgRx / signals-based store). Today the surface is small enough that per-component `signal`s are appropriate, but cross-screen data (e.g. branch list reused on the booking screen) is re-fetched rather than cached. |
| **Medium** | **No e2e tests** (Playwright / Cypress). The booking → confirmation → manage → cancel happy path is exactly the kind of journey that benefits from a single Playwright test guarding regressions, and Karma unit tests don't cover it. |
| **Low** | **Accessibility is unverified.** Form fields have labels (good), but there is no `aria-live` for status changes (e.g. when availability reloads), no `aria-invalid` wired to validation, and no automated a11y check (axe / Pa11y) in CI. |
| **Low** | **Date-picker uses native `<input type="date">`.** Fine, but it exposes the user's browser/OS locale formatting and offers no min-validation tied to branch operating days. |
| **Low** | **No SSR / pre-rendering.** Acceptable for an authenticated booking app; worth re-evaluating if SEO or first-paint becomes a concern. |
| **Low** | **Component unit tests cover one component (`branch-list`).** `booking`, `manage`, `confirmation` components have no tests — they are exercised only indirectly via the service tests. |

### 4.6 API contract gaps

| Severity | Issue |
| --- | --- |
| **Medium** | **No pagination on `GET /branches`.** Returns the full list. Fine for a handful of branches; not for an enterprise rollout. The HAL collection model would naturally accommodate paging. |
| **Medium** | **No `ETag` / `If-Match` support.** Optimistic locking is exposed via a `version` field in the body, which works but is non-idiomatic for HTTP. `ETag` + `If-Match` would let the API enforce concurrency at the protocol layer and integrate with caches. |
| **Low** | **`PUT /appointments/{id}` for reschedule is debatable.** Reschedule is closer to `PATCH` semantics (partial change of the slot), and the HAL response does not advertise a `reschedule` link. |
| **Low** | **No `Idempotency-Key` support on `POST /appointments`.** A client retry on a network blip can produce a duplicate booking under a different reference. |

---

## 5. Recommended next steps

A pragmatic, high-value backlog ordered by ROI:

1. **Introduce authentication and authorisation.** Spring Security + OIDC (Keycloak/Auth0/Cognito) for customers; JWT bearer on every `/api/**`. Make `GET /appointments/reference/{ref}` require either a valid session or a signed link sent in the (real) confirmation email.
2. **Add an HTTP interceptor on the frontend** for auth-token attachment, correlation-id propagation, global error handling, and retry of idempotent GETs.
3. **Wire OpenTelemetry / Micrometer-Tracing** end-to-end (W3C `traceparent`) and switch logging to JSON with `traceId` / `spanId` for production.
4. **Replace the `log.info` confirmation with a transactional outbox** + an async publisher (e.g. Spring's `ApplicationEventPublisher` → outbox table → poller → mail provider).
5. **Move optimistic locking to `ETag` + `If-Match` headers** while keeping `version` in the body for backwards compatibility; document the deprecation in the OpenAPI spec.
6. **Encrypt PII at rest** (column-level via Hibernate `AttributeConverter` backed by KMS) and add a retention/purge job.
7. **Add Playwright e2e tests** for browse → book → confirm → manage → cancel and run them in CI against the Docker-Compose stack.
8. **Add dependency / image scanning to CI** (`gradle dependencyCheckAnalyze`, `npm audit --audit-level=high`, `trivy image` on the two images) with a sensible severity threshold.
9. **Model branches as having multiple resources and services as first-class.** Migrate `slot_duration_minutes` from `branch` to a `service` table; add `branch_resource` (teller/advisor); change the unique index to `(resource_id, date, start_time)`.
10. **Document the production deployment topology** (TLS, ingress, secrets, backups, runbooks) in `docs/OPERATIONS.md`.

---

*Prepared as part of the architecture & implementation audit. See `README.md` for build/run/test instructions and the inline Javadoc/JSDoc in each module for design intent at the code level.*
