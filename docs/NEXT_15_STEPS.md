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

## Follow-on work after the first 15

1. Extend the Compose workbench with payment list, search, and detail views.
2. Surface correlation IDs inside the client UI in addition to server headers and logs.
3. Harden the security baseline with dependency automation, docs, and auth-ready environment shaping.
4. Revisit aggregate lint coverage for `composeApp` once Compose-generated resource sources stop polluting ktlint results.

## Sequencing rule

Do not widen scope randomly. Finish each step with the narrowest validation that can falsify it before moving on.