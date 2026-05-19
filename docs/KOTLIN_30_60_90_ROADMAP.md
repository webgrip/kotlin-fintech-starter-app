# Kotlin 30-60-90 Roadmap

This roadmap treats Kotlin the same way the repo should treat it: not as a syntax badge, but as a platform ownership surface.

The positioning assumption is direct:

- do not sell long Kotlin history you do not have
- do sell fast language acquisition plus backend, DevOps, CI/CD, observability, and Kubernetes ownership
- use this repository as proof that Kotlin can be turned into a reliable engineering standard, not just a language experiment

## Baseline

- Stay on Kotlin `2.3.21` unless a company framework baseline forces otherwise.
- Keep `JDK 21` as the default production target unless a platform constraint requires `17`.
- Prefer typed domain and API models, idempotent write design, explicit persistence behavior, and production-shaped docs.

## First 30 days

Goal: become dangerous in Kotlin fast and finish a credible end-to-end service baseline.

Focus:

- Kotlin syntax fluency: null safety, data classes, sealed types, value classes, collections, and scope-function restraint
- Ktor or Spring backend fundamentals, with explicit transaction and error-boundary thinking
- Gradle Kotlin DSL, version catalogs, and dependency hygiene
- Testing habits: unit tests, integration tests, and API behavior checks
- Production basics: logging, metrics, health/readiness, and containerized local run paths

Repository milestones:

- finish the shared client tests for success and error parsing
- add server-side service boundaries instead of route-local logic
- add ledger entry creation as part of payment authorization
- add a simple domain event publication hook
- improve the Compose workbench state and activity logging

Deliverables:

- one working Kotlin service with idempotent `POST /payments` and `GET /payments/{id}`
- one repo that demonstrates shared contracts, tests, and a usable operator workbench
- one documented set of coding and API conventions grounded in the repo

## Days 31 to 60

Goal: move from working demo to production-shaped starter.

Focus:

- explicit SQL or repository strategy rather than hidden persistence behavior
- PostgreSQL and Flyway as first-class parts of the dev loop
- CI quality gates: formatting, static analysis, tests, coverage, SBOM
- observability defaults: structured logs, metrics, trace hooks, correlation IDs
- repeatable local ops via Docker Compose and scripted validation commands

Repository milestones:

- add PostgreSQL, Flyway, and explicit SQL repositories to `server`
- persist payments and ledger entries with real indexes and constraints
- add integration tests for SQL behavior
- add local Docker Compose for app plus database
- add detekt, ktlint, Kover, and CycloneDX wiring
- add initial CI workflow and container build path

Deliverables:

- a Kotlin fintech starter that survives real persistence and test scrutiny
- an opinionated backend baseline that another service could copy without guesswork
- an initial operational standard for logs, metrics, health, and release hygiene

## Days 61 to 90

Goal: shift from learning Kotlin to owning the Kotlin engineering standard.

Focus:

- platform-level conventions instead of one-off service choices
- service template extraction and shared Gradle/build logic
- API, idempotency, error, and observability standards across services
- security and compliance posture: dependency policy, SBOM retention, image scanning, secret scanning
- deeper Kotlin/JVM tradeoffs: coroutines, blocking boundaries, locking, serialization edge cases, and library design

Repository milestones:

- extract reusable Gradle conventions or build logic
- add deployment scaffolding and environment-ready configuration patterns
- add security baseline docs and dependency automation
- add correlation ID support end to end
- add outbox or event publication standard if the service grows past local events
- add architecture docs and ADRs for persistence, idempotency, and observability decisions

Deliverables:

- a credible Kotlin service template for fintech-oriented backend work
- a repeatable CI/CD and observability baseline
- documented engineering standards that prove platform ownership, not just language familiarity

## What success looks like

By day 90, the strongest story is not "I learned Kotlin." The stronger story is:

- I can establish how Kotlin services are written
- I can establish how they are tested and reviewed
- I can establish how they are observed and deployed
- I can establish how idempotency, money modeling, and operational reliability are standardized

That is the right ramp for a fintech Kotlin platform owner.
