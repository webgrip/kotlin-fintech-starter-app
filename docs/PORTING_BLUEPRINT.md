# Fintech Porting Blueprint

This project should keep the generated Kotlin Multiplatform structure and adapt the old fintech starter app into it rather than copying the old repository shape 1:1.

## Target shape

Use the current modules like this:

- `shared`
  - Shared payment API contract types
  - Shared validation types such as IDs, currency, and amount wrappers
  - Shared client-side request/response models
  - Shared route constants and later a shared Ktor client
  - Cross-platform tests for contracts and validation
- `server`
  - Ktor HTTP API
  - Application services and transaction orchestration
  - Persistence adapters, migrations, and observability
  - Idempotent payment write flow and payment query flow
- `composeApp`
  - Shared Compose payment workbench UI
  - ViewModel state, local validation, request execution, and platform presets
  - Desktop, Android, web, and later iOS-facing client surface as needed
- `iosApp`
  - Native entry shell only

## How this differs from the old app

The old app used Spring Boot for the backend and a separate Compose Multiplatform client module. This generated project already gives us a better split for multiplatform work:

- backend stays isolated in `server`
- all cross-platform contracts belong in `shared`
- all UI targets already converge in `composeApp`

That means the port should preserve the old app's ideas, not its exact framework decisions.

## Source app ideas to preserve

- Payment authorization flow with idempotent writes
- Shared API contract between backend and client
- Ledger-oriented payment model
- Production-shaped structure: docs, tests, observability, migrations, deployment scaffolding
- Operator-friendly client workbench for health checks and payment actions

## Framework adaptations

- Replace Spring MVC controllers with Ktor routes
- Replace Spring validation and exception mapping with Ktor request validation and error responses
- Replace Spring JDBC wiring with explicit SQL in Ktor-friendly server components
- Keep the Compose Multiplatform client idea, but place shared client logic in `shared` when it benefits multiple targets

## Recommended implementation order

### Phase 1: shared contract baseline

- Add serializable payment contracts and validated shared value types in `shared`
- Add tests around contract validation and serialization
- Status: started and landed

### Phase 2: server API baseline

- Add Ktor JSON serialization and health route shape
- Add `POST /payments` and `GET /payments/{id}`
- Return the shared error envelope from validation failures
- Start with in-memory persistence to prove the route and idempotency behavior

### Phase 3: shared client layer

- Add a multiplatform Ktor client in `shared`
- Use shared request/response models end to end
- Add client tests for validation, success parsing, and backend error parsing

### Phase 4: Compose workbench

- Replace the generated greeting UI with a payment console
- Support health check, create payment, fetch payment, and idempotency replay visibility
- Add platform base URL presets for desktop and Android

### Phase 5: persistence and operations

- Add PostgreSQL, Flyway, and explicit SQL repositories in `server`
- Add ledger entries and payment state persistence
- Add local Docker Compose, metrics, and deployment scaffolding

## First delivered slice

The first real port is already in place across `shared`, `server`, and `composeApp`:

- validated `AccountId`, `PaymentId`, `IdempotencyKey`, `CurrencyCode`, and `MoneyAmount`
- `CreatePaymentRequest`, `PaymentResponse`, and `ErrorResponse`
- `PaymentStatus` and payment route constants
- shared serialization and JVM validation tests
- Ktor health and payment routes backed by an in-memory idempotent store
- Compose payment workbench UI that can call health, create payment, and fetch payment

This gives the repo a stable shared contract plus a working vertical slice before real persistence and richer client behavior are added.
