# Best of Both: Integration Roadmap

This document elaborates the plan to merge strengths from `kotlin-fintech-starter-app` into the current KMP architecture without losing the modular design.

## Strategic Goals

1. **Keep** the KMP+Ktor structure and shared contracts as the foundational architecture.
2. **Adopt** operational maturity, security docs, and deployment templates from baseline.
3. **Expand** the Compose client to match or exceed baseline's feature breadth.
4. **Establish** platform-wide hygiene (dependabot, renovate, docs quality, ADRs).
5. **Validate** end-to-end with live deployment path (Helm scaffolding).

## Architecture Alignment

Current repo strength:

- Modular KMP structure (shared contracts, Ktor server, Compose UI all in one repo)
- Explicit JDBC repositories with live integration tests
- Shared client/server contract types
- Custom observability (correlation IDs, metrics registry)
- Clean service/repository boundaries

Baseline repo strength:

- Comprehensive operational documentation (runbook, security baseline, ADRs)
- Helm deployment templates (production-ready)
- Spring Actuator-equivalent health/readiness probes
- Feature-rich Compose client with tabbed/responsive dashboard
- Dependency automation scaffolding (dependabot, renovate)
- OpenAPI contract documentation

## Phase 1: Operations & Documentation (Weeks 1-2)

Adopt baseline's operational maturity without changing core code.

### 1.1 Security & Runbook Docs

- **From baseline**: `docs/SECURITY.md`, `docs/RUNBOOK.md`, `docs/ARCHITECTURE.md`
- **Adapt for Ktor**: Rewrite SECURITY.md to reference Ktor/kotlinx.serialization instead of Spring/Jackson
- **Update runbook**: Change health endpoints from `/actuator/health` to `/health`, metrics from `/actuator/prometheus` to `/metrics`
- **Add ADRs**: Create `docs/adr/` directory with decision records for:
  - 0001: Use Ktor instead of Spring Boot
  - 0002: Use explicit JDBC instead of ORM
  - 0003: Shared contract-first KMP architecture
  - 0004: Compose Multiplatform for all UI targets
  - 0005: Testcontainers for live integration tests

### 1.2 Platform Hygiene

- Add `dependabot.yml` (dependency automation)
- Add `renovate.json` (alternative/complement to dependabot)
- Add `.editorconfig` (code style consistency)
- Add `.github/pull_request_template.md` (PR review checklist)
- Add `Makefile` with common local dev targets

### 1.3 OpenAPI / API Documentation

- Adapt baseline's `docs/api/openapi.yaml` to match current endpoints
- Use Ktor plugins to generate OpenAPI spec at build time (future enhancement)
- Document request/response payloads with examples

### 1.4 Engineering Standards Doc

- Create `docs/ENGINEERING-STANDARDS.md` covering:
  - Kotlin coding conventions (Ktlint, detekt)
  - Testing expectations (unit vs integration)
  - Commit/PR hygiene
  - Dependency review process
  - Security baseline for secrets and credentials

---

## Phase 2: Deployment & Infrastructure (Weeks 3-4)

Add production-ready deployment scaffolding.

### 2.1 Helm Chart

- Copy baseline's `deploy/helm/kotlin-fintech-starter/` and adapt to this repo's naming/structure
- Update chart templates to match:
  - Service: expose `:8080` with health probes
  - Deployment: use `:server:installDist` artifact
  - Secret: PostgreSQL credentials, optional env overrides
  - ConfigMap: optional observability settings (TODO: add later)
- Add Helm validation to CI (helm lint, helm template)

### 2.2 Container Build Enhancement

- Keep existing Dockerfile (multi-stage, Gradle build)
- Add health check to Dockerfile: `HEALTHCHECK CMD curl -f http://localhost:8080/health || exit 1`
- Add image metadata labels (version, build date, source)
- Update container workflow to push to registry (optional: ghcr.io scaffolding)

### 2.3 Observability Infrastructure Config

- Create `observability/prometheus/prometheus.yml` (scrape config for local testing)
- Create `observability/otel-collector-config.yml` (scaffolding for future tracing)
- Update docker-compose to include optional Prometheus container for local metrics testing

---

## Phase 3: Client Feature Parity (Weeks 5-7)

Expand Compose workbench to match or exceed baseline's feature set.

### 3.1 Dashboard Refactor

- Refactor current [composeApp/src/commonMain/kotlin/com/webgrip/kotlin/demo/App.kt](composeApp/src/commonMain/kotlin/com/webgrip/kotlin/demo/App.kt) into tabbed/responsive layout
- Keep [composeApp/src/commonMain/kotlin/com/webgrip/kotlin/demo/FintechWorkbenchStore.kt](composeApp/src/commonMain/kotlin/com/webgrip/kotlin/demo/FintechWorkbenchStore.kt) as-is for state management
- Add responsive layout support (BoxWithConstraints for desktop vs mobile)
- Add Material 3 top app bar with status indicators

### 3.2 Payment Search/List View

- Extend [shared/src/commonMain/kotlin/com/webgrip/kotlin/demo/fintech/PaymentsApiClient.kt](shared/src/commonMain/kotlin/com/webgrip/kotlin/demo/fintech/PaymentsApiClient.kt) to add `searchPayments(debtorId, creditorId, dateRange?)` endpoint
- Add server-side `GET /payments?debtor=...&creditor=...` with pagination
- Render paginated list in Compose with scroll and filter controls

### 3.3 Payment Detail View

- Add detailed card showing full payment state + all ledger entries
- Display linked ledger entries (debit/credit sides) inline
- Add quick-action buttons (retry, void, etc.) if applicable to payment status

### 3.4 Correlation ID Display

- Extract `correlationId()` helper from [server/src/main/kotlin/com/webgrip/kotlin/demo/observability/RequestObservability.kt](server/src/main/kotlin/com/webgrip/kotlin/demo/observability/RequestObservability.kt)
- Add to response headers via existing observability plugin
- Display in client activity log and latest payment detail card

### 3.5 Client Tests for New Features

- Unit tests for new ViewModel/Store logic
- Integration tests against in-memory server for list/search paths
- Responsive layout tests (preview checks for desktop vs mobile constraints)

---

## Phase 4: Quality & Security Hardening (Weeks 8-9)

Lock in platform standards and security practices.

### 4.1 Dependency Scanning & SBOM

- Verify CycloneDX SBOM generation is working (`./gradlew cyclonedxBom`)
- Add GitHub Actions step to fail build if high-severity vulnerabilities found
- Document SBOM publication process (artifact upload)

### 4.2 Expanded Lint/Analysis Config

- Add baseline's `config/detekt/detekt.yml` (more rules than current default)
- Update root detekt config to include complexity, style, and naming rules
- Ensure all modules conform

### 4.3 Secret Scanning

- Add `.github/workflows/secret-scan.yml` workflow (using GitHub native secrets scanning or gitleaks)
- Pre-commit hook scaffolding for local secret detection (optional)

### 4.4 Secure Coding Practices

- Add input validation guard at API boundary (current is basic; tighten to reject bad formats early)
- Document sensitive data handling (what can/cannot be logged)
- Review and harden JDBC queries for injection (already using prepared statements; verify all)

---

## Phase 5: Integration & Validation (Weeks 10-12)

Verify end-to-end flow with production readiness.

### 5.1 Full Local Stack

- Docker Compose with app + Postgres + Prometheus (optional)
- Makefile target: `make up` (start), `make down` (stop), `make logs` (follow logs)
- Smoke test: health check, create payment, fetch payment, search, view detail

### 5.2 Helm Local Testing

- Makefile target: `make helm-dry-run` (validate chart)
- Makefile target: `make helm-install-local` (deploy to local k8s, e.g., kind/minikube)
- Verify app starts, probes pass, metrics endpoint works

### 5.3 CI/CD Completeness

- Update CI workflow to run Helm lint
- Add SBOM generation and artifact upload
- Add container build + push (to test registry)
- Add secret scanning step

### 5.4 Documentation Review

- Verify all README paths match current repo structure
- Add troubleshooting section to RUNBOOK
- Add "Quick Start" section to main README

### 5.5 Final Regression

- Run all tests: `./gradlew clean qualityCheck :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon`
- Verify Helm chart can deploy the image
- Smoke test all major user flows (health, create, search, detail, metrics)

---

## Phase 6: Stretch Goals (If Time Permits)

Beyond baseline parity.

### 6.1 GraphQL/gRPC Experimentation

- Add optional gRPC service for high-performance clients
- Scaffold both alongside REST API

### 6.2 Event Streaming

- Add Kafka/Redis consumer scaffold for published `PaymentAuthorizedEvent`
- Example: forward events to external fraud-check service

### 6.3 API Versioning

- Move endpoints from `/payments` to `/v1/payments` with deprecation path
- Document versioning strategy in ARCHITECTURE

### 6.4 Advanced Metrics

- Extend custom metrics registry with latency histograms and request sizes
- Add Prometheus histogram scraping to docker-compose

---

## File Inventory & Actions

### Phase 1 Files (Operations & Docs)

| File | Action | Source |
|------|--------|--------|
| `docs/SECURITY.md` | Create (adapted from baseline) | Baseline |
| `docs/RUNBOOK.md` | Create (adapted from baseline) | Baseline |
| `docs/ARCHITECTURE.md` | Create (adapted from baseline + current) | Baseline |
| `docs/ENGINEERING-STANDARDS.md` | Create | New |
| `docs/adr/0001-use-ktor-not-spring-boot.md` | Create | New |
| `docs/adr/0002-use-explicit-jdbc.md` | Create | New |
| `docs/adr/0003-shared-contract-first-kmp.md` | Create | New |
| `docs/adr/0004-compose-multiplatform.md` | Create | New |
| `docs/adr/0005-testcontainers-integration.md` | Create | New |
| `.github/dependabot.yml` | Create | Baseline template |
| `renovate.json` | Create | Baseline template |
| `.editorconfig` | Create | Baseline template |
| `.github/pull_request_template.md` | Create | Baseline template |
| `Makefile` | Create | Baseline template + adaptations |
| `docs/api/openapi.yaml` | Create (adapted) | Baseline |

### Phase 2 Files (Deployment)

| File | Action | Source |
|------|--------|--------|
| `deploy/helm/kotlin-fintech-starter/Chart.yaml` | Create | Baseline |
| `deploy/helm/kotlin-fintech-starter/values.yaml` | Create | Baseline |
| `deploy/helm/kotlin-fintech-starter/templates/deployment.yaml` | Create (adapt) | Baseline |
| `deploy/helm/kotlin-fintech-starter/templates/service.yaml` | Create (adapt) | Baseline |
| `deploy/helm/kotlin-fintech-starter/templates/secret.yaml` | Create (adapt) | Baseline |
| `deploy/helm/kotlin-fintech-starter/templates/_helpers.tpl` | Create | Baseline |
| `Dockerfile` | Update (add health check, labels) | Current |
| `docker-compose.yaml` | Update (add Prometheus) | Current |
| `observability/prometheus/prometheus.yml` | Create | Baseline |
| `observability/otel-collector-config.yml` | Create (scaffolding) | Baseline |
| `.github/workflows/ci.yml` | Update (add helm lint) | Current |

### Phase 3 Files (Client)

| File | Action | Source |
|------|--------|--------|
| `composeApp/src/commonMain/kotlin/com/webgrip/kotlin/demo/App.kt` | Refactor (responsive layout) | Current |
| `server/src/main/kotlin/com/webgrip/kotlin/demo/Application.kt` | Update (add search endpoint) | Current |
| `shared/src/commonMain/kotlin/com/webgrip/kotlin/demo/fintech/PaymentsApiClient.kt` | Update (add search method) | Current |
| `composeApp/src/commonMain/kotlin/.../PaymentListView.kt` | Create (new) | New |
| `composeApp/src/commonMain/kotlin/.../PaymentDetailView.kt` | Create (new) | New |

### Phase 4 Files (Quality)

| File | Action | Source |
|------|--------|--------|
| `config/detekt/detekt.yml` | Create | Baseline |
| `.github/workflows/secret-scan.yml` | Create | New |
| `build.gradle.kts` | Update (add secret scan step) | Current |

### Phase 5+ Files (Validation/Stretch)

| File | Action | Source |
|------|--------|--------|
| `Makefile` | Update (add test targets) | Phase 1 creation |
| `docs/ARCHITECTURE.md` | Update (document GraphQL/gRPC sketches) | Phase 1 creation |

---

## Success Criteria

1. All Phase 1 docs are present and accurate.
2. CI workflow includes Helm validation and passes.
3. Local `make up` + smoke test succeeds on any machine with Docker + Java 21.
4. Helm deployment to local k8s passes health probes and metrics endpoint works.
5. Compose client renders tabbed layout on desktop, mobile-optimized on narrow screens.
6. Correlation IDs appear in client activity log and are echoed in server responses.
7. Payment search endpoint returns paginated results.
8. No regressions in existing tests: `./gradlew clean qualityCheck :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon` passes.
9. SBOM artifact is uploaded on every build.
10. Documentation is complete enough for a new developer to go from clone to `make up` in < 10 minutes.

---

## Sequencing & Dependencies

- Phases 1 & 2 are independent; can run in parallel
- Phase 3 depends on Phase 1 (docs provide context)
- Phase 4 can start after Phase 1 docs are done
- Phase 5 requires all of Phases 1-4 to be substantially complete
- Phase 6 is optional and starts only after Phase 5 validates successfully

Estimated timeline: 12 weeks at half-time effort, or 6 weeks at full focus.
