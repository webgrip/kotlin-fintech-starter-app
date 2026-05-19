# Kotlin Demo Fintech Starter

This repository is now a Kotlin Multiplatform fintech starter rather than the stock template. It keeps the backend contract shared across platforms, exposes a small Ktor payment API, and ships a Compose workbench that can exercise the API from desktop, Android, and web targets.

## Modules

- `shared`: payment and ledger contracts, validation helpers, and a multiplatform payments API client.
- `server`: Ktor service with typed routes, idempotent payment creation, JDBC repositories, Flyway migrations, and request observability.
- `composeApp`: Compose Multiplatform workbench for health checks, payment creation, payment fetch, and recent activity.
- `iosApp`: native iOS shell for the shared Compose app.

## Implemented backend slice

- `GET /health`
- `GET /metrics`
- `POST /payments`
- `GET /payments/{id}`
- `X-Correlation-Id` request and response support
- PostgreSQL-backed production wiring with Flyway migrations

Example create request:

```bash
curl -i http://localhost:8080/payments \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-payment-001' \
  -d '{
    "debtorAccountId": "11111111-1111-1111-1111-111111111111",
    "creditorAccountId": "22222222-2222-2222-2222-222222222222",
    "amount": "125.50",
    "currency": "USD"
  }'
```

## Local run paths

### Full stack with Docker

```bash
docker compose up --build
```

This starts:

- PostgreSQL on `localhost:5432`
- the Ktor app on `localhost:8080`

### Server from Gradle

The production module defaults to these local database settings:

- `DATABASE_URL=jdbc:postgresql://localhost:5432/fintech`
- `DATABASE_USERNAME=fintech`
- `DATABASE_PASSWORD=fintech`

So if PostgreSQL is running locally, this is enough:

```bash
./gradlew :server:run
```

### Compose workbench

```bash
./gradlew :composeApp:run
```

Other useful targets:

- Android: `./gradlew :composeApp:assembleDebug`
- Web: `./gradlew :composeApp:jsBrowserDevelopmentRun`
- Wasm web: `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`

## Validation

Primary quality gate:

```bash
./gradlew clean qualityCheck --no-daemon
```

Focused regression command:

```bash
./gradlew :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon
```

`server:test` now includes Testcontainers-backed JDBC repository integration tests, so Docker must be available when that task runs.

`qualityCheck` currently runs ktlint on the handwritten `shared` and `server` modules, plus detekt, coverage, and SBOM generation across the repo. This keeps the aggregate gate stable while Compose-generated resource files still produce noisy ktlint failures.

## Repo docs

- `docs/PORTING_BLUEPRINT.md`: mapping from the original fintech app into this repo
- `docs/IMPLEMENTATION_BACKLOG.md`: delivered scope and remaining gaps
- `docs/KOTLIN_30_60_90_ROADMAP.md`: platform roadmap
- `docs/NEXT_15_STEPS.md`: completed baseline sequence plus follow-on work