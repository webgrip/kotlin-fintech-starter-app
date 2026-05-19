# Fintech Implementation Backlog

This backlog is ordered to keep momentum high while preserving the general idea of the old fintech starter app.

## Done

- Shared payment contract slice added in `shared`
- Shared ledger contract slice added in `shared`
- Shared payments API client added in `shared`
- Shared validation tests added and passing via `./gradlew :shared:jvmTest --no-daemon`
- Ktor content negotiation and JSON serialization baseline implemented in `server`
- Ktor `GET /health`, `POST /payments`, and `GET /payments/{id}` baseline implemented in `server`
- In-memory idempotency replay behavior implemented in `server`
- Server-side payment service and repository boundary extracted from route-local logic
- Ledger entry creation hooks implemented in the payment flow
- Domain event publication hook implemented in `server`
- PostgreSQL, Flyway, HikariCP, and JDBC repositories added for the production path
- Postgres-backed integration tests added for `JdbcPaymentRepository` and `JdbcLedgerRepository`
- Local `compose.yaml` stack added for app plus database
- Request correlation IDs and Prometheus-style `/metrics` endpoint added
- Focused server tests passing via `./gradlew :server:test --no-daemon`
- Compose payment workbench baseline implemented in `composeApp`
- Compose workbench state store and activity log implemented in `composeApp`
- Desktop compile validation passing via `./gradlew :composeApp:compileKotlinJvm --no-daemon`
- Root `qualityCheck` gate now passing via `./gradlew clean qualityCheck --no-daemon`
- CI workflow and container workflow added in `.github/workflows`
- 30-60-90 Kotlin platform roadmap documented in `docs/KOTLIN_30_60_90_ROADMAP.md`
- Ordered execution plan documented in `docs/NEXT_15_STEPS.md`

## P0: make the new base coherent

- [x] Add Ktor content negotiation and JSON serialization in `server`
- [x] Replace the generated root route with a typed health response
- [x] Implement `POST /payments` using the shared `CreatePaymentRequest`
- [x] Implement `GET /payments/{id}` using the shared `PaymentResponse`
- [x] Add an in-memory payment store with idempotency-key replay behavior
- [x] Return a consistent shared `ErrorResponse` from bad requests
- [x] Add focused server tests for create, replay, fetch, and validation paths

## P1: make the client useful

- [x] Add a multiplatform payments API client in `shared`
- [x] Replace the greeting UI in `composeApp` with a payment workbench
- [x] Add UI state for base URL, payment fields, idempotency key, and activity log
- [x] Add actions for health check, create payment, and fetch payment
- [x] Add desktop and Android base URL presets
- [x] Add shared client tests for local validation and error parsing

## P2: move from demo state to starter state

- [x] Add server-side application service boundaries instead of route-local logic
- [x] Add ledger entry creation as part of payment authorization
- [x] Add simple domain event publication hook
- [x] Add request validation helpers so server and client use the same shared types
- [x] Add payment status transitions beyond the single happy path where needed

## P3: restore persistence and operational posture

- [x] Add PostgreSQL, Flyway, and explicit SQL repositories to `server`
- [x] Persist payments and ledger entries with real indexes and constraints
- [x] Add integration tests for SQL behavior
- [x] Add local Docker Compose for app plus database
- [x] Add actuator-equivalent metrics and readiness behavior in Ktor

## P4: restore product and platform depth

- [x] Add observability wiring, Prometheus scraping, and tracing hooks
- [x] Add deployment scaffolding for container build and initial CI workflow
- [ ] Add security baseline docs and dependency automation
- [ ] Add payment list or search UI and payment detail view
- [ ] Add correlation ID display in the client workbench
- [ ] Add authenticated environments only when the local flow is solid

## Remaining gaps

- Expand the Compose workbench beyond the single create/fetch flow into list, search, and detail views
- Decide whether to lint `composeApp` in the aggregate gate once Compose-generated resource files stop creating ktlint-only noise
- Add security and deployment hardening beyond the initial container and CI baseline

## Decisions to keep from the old app

- Keep idempotency as a first-class write concern
- Keep explicit SQL rather than hiding persistence behavior behind a heavy ORM
- Keep the backend/client contract shared and typed
- Keep the repo production-shaped even while the feature set is still small
