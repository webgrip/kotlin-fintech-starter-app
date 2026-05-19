# ADR-0003: Contract-First Shared Types (Kotlin Multiplatform)

**Date:** 2026-05-19
**Status:** Accepted
**Context:** Designing the API contract between server and multiple client targets (Android, iOS, Web, Desktop).

## Problem

Traditionally, server and clients are separate projects that evolve independently, leading to:

1. Version mismatch (client sends v1 request, server expects v2)
2. Data mapping errors (server serializes Money as string, client expects number)
3. Duplicate logic (validation happens on both sides, sometimes inconsistently)
4. Slow feedback (client developer waits for server API docs)

## Decision

Define all API contracts (request/response types, validation rules, error codes) once in a shared Kotlin module, and both server and clients depend on these shared types.

## Rationale

1. **Single source of truth**: Types like `PaymentResponse`, `CreatePaymentRequest` are defined once in `shared/commonMain`.
2. **Compile-time safety**: Server and client code compiles against the same types; mismatches are caught immediately.
3. **Shared validation**: Amount and currency validation logic lives in `Validation.kt`, reused by both server and clients.
4. **Multiplatform**: Shared module compiles to JVM, JS, and native targets, enabling a single workbench UI across platforms.
5. **Fast feedback**: Client developers see API changes immediately when they pull the code; no waiting for docs.

## Implementation

- `shared/commonMain/kotlin/com/webgrip/kotlin/demo/fintech/`: Domain contracts (PaymentId, CreatePaymentRequest, etc.)
- `shared/commonMain/kotlin/com/webgrip/kotlin/demo/fintech/PaymentsApiClient.kt`: Core HTTP client logic
- `shared/{platform}Main/kotlin/...`: Platform-specific HTTP implementations (JVM uses Java HttpClient, Android uses OkHttp stub, etc.)
- All types use `@Serializable` from kotlinx.serialization for universal JSON compatibility

## Consequences

- Server and client must be updated together if contract changes
- No freedom for clients to diverge from API contract
- Shared module cannot have heavy dependencies (keeps build fast)
- Requires discipline: if a type is in shared, it must truly be contract-level (not implementation detail)

## Alternatives Considered

1. **Separate API specs** (OpenAPI/GraphQL)
   - Pros: Decoupled server and clients, can evolve independently
   - Cons: Manual type generation, requires tooling, version sync still needed

2. **Code generation from baseline** (gRPC, Protobuf)
   - Pros: Type-safe, language-agnostic
   - Cons: Complex build, generated code can obscure intent

3. **Shared types library** (our choice)
   - Pros: True single source of truth, compile-time safety
   - Cons: Tight coupling, coordinated releases

## Related Decisions

- ADR-0004: Compose Multiplatform (shares same types across all UI targets)
- ADR-0005: Testcontainers for integration tests (validates contract with live server)
