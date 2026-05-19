# ADR-0001: Use Ktor Instead of Spring Boot

**Date:** 2026-05-19
**Status:** Accepted
**Context:** Choosing between Spring Boot and Ktor for the HTTP server framework.

## Problem

The baseline kotlin-fintech-starter-app uses Spring Boot for HTTP routing and dependency injection. As we transition to a Kotlin Multiplatform architecture, we need a lighter-weight server framework that:

1. Doesn't impose a heavy framework footprint
2. Works well in a modular, multi-target project
3. Provides clean, expressive routing DSL
4. Supports custom observability and plugins

## Decision

Use **Ktor** as the HTTP server framework for the server module.

## Rationale

1. **Lightweight**: Ktor has minimal dependencies compared to Spring Boot's extensive starter packages.
2. **Composability**: Ktor plugins are easy to understand and test in isolation (vs Spring's magical autoconfiguration).
3. **Multiplatform-friendly**: Ktor works across JVM, JS, and native targets, aligning with KMP philosophy.
4. **Explicit routing**: Ktor's DSL-based routing makes HTTP contracts explicit in code (no annotations scattered across the codebase).
5. **Custom observability**: Building a correlation ID plugin or metrics registry is straightforward in Ktor.

## Consequences

- No Spring Actuator or Spring Data JPA; we must implement operational features manually.
- Ktor's default error handling requires explicit exception mapping (no global exception handler by default).
- Team must learn Ktor idioms (plugins, application calls, suspend functions).
- Spring Boot integrations (e.g., Spring Cloud, Spring Security) are not available; we handle authentication/TLS at reverse proxy layer instead.

## Alternatives Considered

1. **Spring Boot** (baseline approach)
   - Pros: Mature ecosystem, familiar patterns
   - Cons: Heavy framework overhead, tight coupling to Spring conventions

2. **Quarkus**
   - Pros: Cloud-native, fast startup
   - Cons: Less Multiplatform-friendly, still Spring-like abstractions

3. **Javalin**
   - Pros: Lightweight routing DSL
   - Cons: Smaller community, less feature-rich observability

## Related Decisions

- ADR-0002: Explicit SQL repositories (avoids Spring Data JPA)
- ADR-0004: Testcontainers for integration tests (avoids Spring Test)
