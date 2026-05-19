# Initial 15 Steps Completed

The original 15-step execution sequence for turning this repo into a credible Kotlin fintech starter is now complete at the baseline level.

## Delivered sequence

- [x] Add shared client tests
- [x] Move Compose UI state into a dedicated model
- [x] Add activity log and result snapshots in the client
- [x] Introduce ledger entry contracts in `shared`
- [x] Add server-side ledger service hooks
- [x] Add a simple domain event publication hook
- [x] Split server packages by responsibility
- [x] Add request and error helpers shared across routes
- [x] Add PostgreSQL and Flyway to `server`
- [x] Replace the in-memory repository with explicit SQL repositories for the production path
- [x] Persist ledger entries with constraints and indexes
- [x] Add local Docker Compose for app and database
- [x] Add code-quality gates
- [x] Add CI workflow and container build path
- [x] Add observability and correlation IDs

## Current validation checks

- `./gradlew clean qualityCheck --no-daemon`
- `./gradlew :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon`

## Follow-on work: Integration with Baseline Best Practices

The repo now implements a complete KMP fintech starter. The next priority is to merge the best practices and operational maturity from `kotlin-fintech-starter-app` (baseline) without compromising the current modular architecture.

See `docs/BEST_OF_BOTH_INTEGRATION_PLAN.md` for the elaborated 6-phase roadmap covering:

**Phase 1: Operations & Documentation**

- Adopt baseline's security runbook, architecture docs, ADRs
- Add dependabot/renovate for dependency automation
- Create OpenAPI documentation

**Phase 2: Deployment & Infrastructure**

- Add Helm chart for production-ready Kubernetes deployments
- Enhance Dockerfile with health checks and metadata
- Add observability infrastructure config (Prometheus, OpenTelemetry scaffolding)

**Phase 3: Client Feature Parity**

- Refactor workbench into responsive tabbed layout (desktop vs mobile)
- Add payment search/list view with pagination
- Add payment detail view with linked ledger entries
- Surface correlation IDs in the client

**Phase 4: Quality & Security Hardening**

- Adopt baseline's detekt configuration
- Add secret scanning to CI
- Verify SBOM and dependency scanning

**Phase 5: Integration & Validation**

- Full local stack with Makefile targets
- Helm deployment to local k8s
- Smoke tests and regression validation
- Documentation completeness review

**Phase 6: Stretch Goals**

- GraphQL/gRPC experimentation
- Event streaming integration
- API versioning strategy
- Advanced metrics (histograms, request sizes)

Estimated scope: 12 weeks at half-time, or 6 weeks at full focus.

## Sequencing rule

Do not widen scope randomly. Finish each step with the narrowest validation that can falsify it before moving on.
