# ADR-0005: Testcontainers for SQL Integration Tests

**Date:** 2026-05-19
**Status:** Accepted
**Context:** Ensuring JDBC repository code is correct without mocking the database.

## Problem

Unit tests with in-memory data structures don't catch real SQL errors (typos, constraint violations, type mismatches). Yet spinning up a real PostgreSQL for every developer and CI run traditionally adds complexity.

## Decision

Use **Testcontainers** to spin up ephemeral PostgreSQL containers during test execution.

## Rationale

1. **Live testing**: Tests run against actual PostgreSQL, catching real SQL errors.
2. **Isolation**: Each test class gets a fresh database; no test data leakage.
3. **No manual setup**: Developers don't need to install PostgreSQL locally for testing; Docker Compose is only needed for the running server.
4. **CI-friendly**: Same tests run in CI without special setup (CI runner must have Docker).
5. **Flyway integration**: Migrations run automatically during test setup, validating schema evolution.

## Implementation

- `server/src/test/kotlin/com/webgrip/kotlin/demo/persistence/PostgresIntegrationDatabase.kt`: Testcontainers utility to create datasources
- `JdbcPaymentRepositoryIntegrationTest`, `JdbcLedgerRepositoryIntegrationTest`: Tests that use live Postgres
- `@BeforeTest` creates datasource and runs Flyway; `@AfterTest` closes connection

## Consequences

- Tests are slower (Docker startup overhead, ~5-10 seconds per test class)
- Docker must be available on developer machines and CI runners
- Test database is dropped after each test (clean slate, but slow)
- Requires careful test isolation to avoid flaky tests

## Alternatives Considered

1. **In-memory databases** (H2, SQLite)
   - Pros: Fast tests, no Docker dependency
   - Cons: SQL syntax differences, missing PostgreSQL-specific features

2. **Mocked repositories** (Mockk)
   - Pros: Fast tests, no real database
   - Cons: Doesn't catch real SQL errors

3. **Manual Docker + shared database**
   - Pros: Reusable database across tests
   - Cons: Test isolation issues, manual cleanup

4. **Testcontainers** (our choice)
   - Pros: Real database, test isolation, automatic cleanup
   - Cons: Slower, Docker dependency

## Related Decisions

- ADR-0002: Explicit JDBC (what we're testing)
- ADR-0001: Ktor (server that uses these repositories)
