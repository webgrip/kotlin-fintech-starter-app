# ADR-0002: Use Explicit JDBC Repositories Instead of ORM

**Date:** 2026-05-19
**Status:** Accepted
**Context:** Choosing between an ORM (JPA/Hibernate, jOOQ) and explicit JDBC for persistence.

## Problem

The baseline Spring Boot app uses Spring Data JPA for database access. As we move to Ktor, we need a persistence strategy that:

1. Remains explicit and debuggable (we can read the SQL)
2. Avoids the performance overhead of ORM lazy loading and N+1 queries
3. Works well with our contract-first approach (no magic object mapping)
4. Supports easy testing with Testcontainers

## Decision

Use **explicit JDBC with prepared statements** for all database access.

## Rationale

1. **Explicitness**: SQL is visible in code; no hidden queries or lazy-loading gotchas.
2. **Performance**: Direct JDBC is faster than ORM proxies and magic; no N+1 query surprises.
3. **Debugging**: When a query fails, we see the exact SQL in the error message.
4. **Simplicity**: JDBC + HikariCP is straightforward; no need to understand JPA annotations.
5. **Testability**: Prepared statements make injection attacks impossible; integration tests are simple.

## Implementation

- `PaymentRepository` and `LedgerRepository` interfaces define persistence contracts.
- `JdbcPaymentRepository` and `JdbcLedgerRepository` implement interfaces using prepared statements.
- All parameterized queries use `?` placeholders and `statement.setObject()`.
- No string concatenation in SQL; no raw user input in queries.

## Consequences

- Must write SQL manually (more code than JPA, but still readable).
- Responsible for connection pooling (use HikariCP) and resource cleanup.
- No automatic schema generation; rely on Flyway migrations.
- Bulk operations require manual batching (statement.addBatch()).

## Alternatives Considered

1. **Spring Data JPA** (baseline approach)
   - Pros: Less boilerplate, automatic CRUD
   - Cons: Hidden queries, N+1 risk, tight coupling to Spring

2. **jOOQ**
   - Pros: Type-safe SQL builder, still explicit SQL
   - Cons: Extra build step for code generation, added dependency

3. **Exposed** (Kotlin DSL)
   - Pros: Kotlin-native DSL, type-safe
   - Cons: Still abstracts away some SQL details

4. **JDBC + Hikari** (our choice)
   - Pros: Simple, explicit, no magic
   - Cons: More code, manual resource management

## Related Decisions

- ADR-0001: Use Ktor (avoids Spring Data ecosystem)
- ADR-0004: Testcontainers for integration tests (live JDBC testing)
- ADR-0005: Contract-first Kotlin (values match JDBC result mapping)
