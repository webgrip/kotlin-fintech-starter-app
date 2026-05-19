# Architecture

This document describes the overall architecture of the kotlin-demo fintech starter.

## Overview

kotlin-demo is a Kotlin Multiplatform (KMP) fintech starter that combines:

- **Server**: Ktor-based REST API for payment processing
- **Shared**: Typed contracts and API client shared across all platforms
- **UI**: Compose Multiplatform workbench (Android, iOS, Desktop, Web)

The core philosophy is **contract-first design**: the domain logic and API types are defined once in the shared module, and both the server and clients depend on these shared types for end-to-end type safety.

## Modules

### `shared/`

Multiplatform Kotlin code shared across server and all UI targets.

**Key packages:**

- `com.webgrip.kotlin.demo.fintech`: Payment and ledger domain contracts (DTOs, enums, value classes)
- `com.webgrip.kotlin.demo.fintech`: Multiplatform HTTP client (`PaymentsApiClient` with platform-specific implementations)
- Validation helpers (amount, currency, idempotency key)

**Platforms supported:**

- `commonMain`: Types, validation, API client core
- `commonTest`: Contract tests
- `jvmMain`: JVM HTTP implementation (Java HttpClient)
- `androidMain`: Android HTTP implementation
- `iosMain`: iOS HTTP implementation (stub; not yet implemented)
- `jsMain`: JavaScript HTTP implementation (stub; not yet implemented)
- `wasmJsMain`: WebAssembly JavaScript HTTP implementation (stub; not yet implemented)

**Key design:**

- No external dependencies except Kotlin stdlib and kotlinx.serialization
- Value classes for typed IDs (PaymentId, AccountId, etc.)
- Sealed interfaces for result types (ApiCallResult.Success, .Failure)
- ISO 8601 timestamps as strings for universal compatibility

### `server/`

Ktor-based HTTP server and application logic.

**Key packages:**

- `com.webgrip.kotlin.demo`: Main Ktor module and server bootstrap
- `com.webgrip.kotlin.demo.payments`: Payment service, repository interface, JDBC implementation
- `com.webgrip.kotlin.demo.ledger`: Ledger service, repository interface, JDBC implementation
- `com.webgrip.kotlin.demo.events`: Domain event types and publisher interface
- `com.webgrip.kotlin.demo.config`: Database factory and Flyway configuration
- `com.webgrip.kotlin.demo.observability`: Correlation ID plugin, metrics registry, request logging
- `com.webgrip.kotlin.demo.http`: API boundary helpers (error responses, ID parsing)

**Key design:**

- Service layer (`PaymentService`) orchestrates repositories and events
- Repository pattern for persistence abstraction (interface + JDBC implementation)
- Custom Ktor plugin for correlation ID generation, request metrics, and logging
- Prepared statements for all SQL to prevent injection
- Explicit error responses with structured codes and messages

**Dependencies:**

- Ktor 3.4.3 for HTTP server and routing
- kotlinx.serialization for JSON
- HikariCP for connection pooling
- Flyway for database migrations
- PostgreSQL JDBC driver

### `composeApp/`

Compose Multiplatform UI workbench.

**Key packages:**

- `com.webgrip.kotlin.demo`: Main UI component (`App`), platform-specific launchers
- `com.webgrip.kotlin.demo`: Workbench state store (`FintechWorkbenchStore`)

**Key design:**

- State store holds all UI state (form inputs, activity log, latest payment)
- Actions are suspend functions that call the shared HTTP client
- UI responds reactively to state changes
- Platform-specific base URL presets (localhost for desktop, 10.0.2.2 for Android emulator)

**Target platforms:**

- `jvmMain`: Desktop (Gradle run via Desktop)
- `androidMain`: Android (native Gradle build)
- `iosMain`: iOS (native via Xcode)
- `webMain`: Browser (HTML5 canvas)
- `jsMain`: JavaScript (Wasm alternative)

## Data Flow

### Payment Creation

1. **UI** (Compose workbench) collects form inputs (debtor, creditor, amount, currency)
2. **UI** generates idempotency key
3. **Shared client** sends HTTP POST to `POST /payments` with idempotency key header
4. **Server** (Ktor) receives request, extracts idempotency key
5. **PaymentService** checks if idempotency key exists (replay check)
   - If exists: return existing payment with 200 OK + `Idempotent-Replay: true` header
   - If new: create payment, append ledger entries, publish event, return 201 CREATED
6. **Repository** (JDBC) persists payment and ledger entries in PostgreSQL
7. **Response** is serialized to JSON and returned to client
8. **UI** receives response, updates activity log and latest payment display

### Payment Fetch

1. **UI** enters payment ID and clicks "Fetch"
2. **Shared client** sends HTTP GET to `GET /payments/{id}`
3. **Server** receives request, parses ID
4. **PaymentService** queries repository
5. **Repository** executes SQL query and returns payment
6. **Response** is serialized and returned (200 OK or 404 Not Found)
7. **UI** displays payment details and linked ledger entries

## Persistence Layer

### Schema

- `payments` table: payment records with status, amounts, timestamps, idempotency key
- `ledger_entries` table: double-entry ledger records (debit/credit) linked to payments
- Indexes on frequently-queried columns (created_at, account IDs)
- Foreign key constraint from ledger_entries.payment_id to payments.id

### Migrations

- Flyway manages schema evolution
- Migration files in `server/src/main/resources/db/migration/`
- Each migration has V{N}__{description}.sql naming convention

### Transaction Model

- No explicit transaction demarcation in current code
- Each repository method operates in autocommit mode
- Idempotency key uniqueness is enforced at database level (unique constraint)

**Future:** Add explicit transaction boundaries for atomicity (payment + ledger write together)

## Observability

### Request Correlation

- `RequestObservabilityPlugin` (Ktor plugin) generates or extracts `X-Correlation-Id` header
- Correlation ID is attached to all logs for that request
- Correlation ID is echoed in the response header

### Metrics

- Custom `RequestMetricsRegistry` tracks:
  - Total requests handled
  - Per-path request counts
- Prometheus-format output at `GET /metrics`
- No dependency on Prometheus client library (manually formatted text)

### Logging

- Logback for structured logging (SLF4J)
- Request log includes: correlation ID, HTTP method, path, status, timestamp
- Application logs written to stdout (Kubernetes-friendly)

## Error Handling

### API Errors

- All errors return a structured `ErrorResponse` JSON with:
  - `code`: machine-readable error identifier (e.g., `bad_request`, `not_found`)
  - `message`: human-readable error message
  - `details`: optional field-level errors (e.g., validation failures)

### HTTP Status Codes

- 200 OK: Successful GET, or replay of payment creation (idempotent)
- 201 CREATED: New payment created
- 400 Bad Request: Validation failure (invalid amount, wrong format, missing header)
- 404 Not Found: Payment ID not found
- 500 Internal Server Error: Database failure or unexpected condition

### Exception Handling

- Routes catch `ContentTransformationException` for invalid JSON
- Routes catch `IllegalArgumentException` for validation failures
- Uncaught exceptions result in 500 and are logged with correlation ID

## Deployment

### Local Development

- Docker Compose brings up PostgreSQL and app containers
- Gradle tasks run server locally: `./gradlew :server:run`
- Compose workbench runs locally: `./gradlew :composeApp:run`

### Container Image

- Multi-stage Dockerfile: compile stage (Gradle build), runtime stage (JRE + app JAR)
- Image uses `temurin:21-jre-alpine` as base
- Server JAR is run with `java -jar` in foreground

### Kubernetes (Helm)

- Helm chart in `deploy/helm/kotlin-fintech-starter/` (future: migrate to this repo)
- Service exposes port 8080
- Deployment pulls image, sets environment variables for database
- Health probes check `GET /health` for readiness

## Quality Gates

### Build-Time Checks

- **ktlint**: Kotlin code formatting (enforced on `shared` and `server` modules)
- **detekt**: Static analysis (naming, complexity, style rules)
- **Kover**: Code coverage (generates reports, fails on low coverage in P0 paths)
- **CycloneDX**: SBOM generation for supply chain visibility

### Runtime Checks (Tests)

- **shared:jvmTest**: Shared contract tests (validation, serialization, client)
- **server:test**: Server route tests and Testcontainers integration tests
- **composeApp:compileKotlinJvm**: Desktop compilation check (no runtime tests yet)

### CI/CD

- GitHub Actions workflow runs quality gates and tests on every PR and push
- SBOM artifact is uploaded to CI
- Container image is built on main branch pushes (future: push to registry)

## Future Enhancements

### Transactions

- Add explicit transaction demarcation (Spring TX, Quarkus TX, or manual JDBC)
- Ensure payment + ledger write atomicity

### Search & Pagination

- Add `GET /payments?debtor={id}&creditor={id}` with offset/limit pagination
- Update UI to show payment list and search filters

### API Versioning

- Move endpoints from `/payments` to `/v1/payments`
- Plan deprecation path for future versions

### Event Streaming

- Integrate Kafka or Redis for `PaymentAuthorizedEvent` distribution
- Example: forward events to external fraud-check or notification service

### Advanced Observability

- Distributed tracing (OpenTelemetry)
- Prometheus scraping of latency histograms
- Custom metrics for payment volumes, failure rates

### Authentication & Authorization

- JWT or OAuth2 for API authentication
- RBAC for fine-grained payment permissions

### GraphQL / gRPC

- Experimental GraphQL layer on top of existing REST
- gRPC service for high-performance client integration
