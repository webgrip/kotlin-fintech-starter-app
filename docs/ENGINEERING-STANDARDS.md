# Engineering Standards

This document outlines the engineering practices and standards for the kotlin-demo fintech starter.

## Code Style & Formatting

### Kotlin Code

- Follow Kotlin coding conventions: <https://kotlinlang.org/docs/coding-conventions.html>
- Enforce via **ktlint**: `./gradlew ktlintCheckAll` (CI gate) and `./gradlew ktlintFormat` (auto-fix)
- Max line length: 120 characters (enforced by ktlint)
- Indentation: 4 spaces (no tabs)
- Use trailing commas in multi-line lists (ktlint default)

### Naming Conventions

- Classes: PascalCase (e.g., `PaymentService`, `CreatePaymentRequest`)
- Functions and properties: camelCase (e.g., `createPayment`, `isAuthorized`)
- Constants: UPPER_SNAKE_CASE (e.g., `MAX_AMOUNT`, `DEFAULT_POOL_SIZE`)
- Private properties: camelCase with underscore prefix optional (e.g., `_state` or `state`)
- Avoid single-letter names except for loop indices (i, j, k)

### Function Design

- Keep functions small (aim for < 20 lines; if larger, split into helpers)
- Use early returns to reduce nesting
- Prefer immutable data; use `val` over `var`
- Avoid mutable class properties; use value objects and return new instances

### Comments

- Avoid comment clutter; code should be self-documenting
- Use comments for "why", not "what" (the code shows what; comments explain intent)
- KDoc comments for public functions:

  ```kotlin
  /**
   * Creates a new payment with debit/credit ledger entries.
   *
   * @param request The payment creation request
   * @return CreatePaymentResult indicating success or duplicate
   * @throws IllegalArgumentException if request validation fails
   */
  fun createPayment(request: CreatePaymentRequest): CreatePaymentResult
  ```

### No Magic Numbers

- Extract numeric literals to named constants:

  ```kotlin
  const val FRACTIONAL_DIGITS = 4
  const val MAX_AMOUNT = 999_999_999.99
  ```

## Testing Standards

### Test Coverage

- Aim for > 80% coverage on critical paths (services, repositories, API boundaries)
- Use ktlint and detekt to enforce code quality in test code too

### Unit Tests

- Test business logic in isolation (no database, no network)
- Use Mockk or Kotlin lambda mocks for dependencies
- Test happy path and error cases
- File naming: `{ClassName}Test.kt` (e.g., `PaymentServiceTest.kt`)
- Test class naming: `{ClassName}Test` (e.g., class `PaymentServiceTest`)

Example:

```kotlin
class PaymentServiceTest {
    @Test
    fun `creates payment and appends ledger entries on first request`() {
        val service = PaymentService(mockRepository, mockLedgerRepository, mockPublisher, fixedClock)
        val result = service.createPayment(createPaymentRequest)

        assertIs<CreatePaymentResult.Created>(result)
        assertEquals("AUTHORIZED", result.payment.status)
    }

    @Test
    fun `returns duplicate on idempotency key match`() {
        // ... setup ...
        val result1 = service.createPayment(request)
        val result2 = service.createPayment(request)

        assertIs<CreatePaymentResult.Duplicate>(result2)
    }
}
```

### Integration Tests

- Test code that talks to real PostgreSQL (via Testcontainers)
- Use `PostgresIntegrationDatabase` helper for setup/teardown
- File naming: `{ClassName}IntegrationTest.kt`
- Keep integration tests focused (one repository or API endpoint per test class)

Example:

```kotlin
class JdbcPaymentRepositoryIntegrationTest {
    @Test
    fun `saves payment and retrieves by id`() {
        val dataSource = PostgresIntegrationDatabase.createDataSource()
        val repo = JdbcPaymentRepository(dataSource)

        val payment = createTestPayment()
        repo.save(payment)

        val retrieved = repo.findById(payment.id)
        assertEquals(payment, retrieved)
    }
}
```

### Test Data

- Use factory functions or builder patterns for test data:

  ```kotlin
  fun createTestPayment(
      debtor: String = "account-1",
      creditor: String = "account-2",
      amount: String = "100.50"
  ): PaymentResponse = PaymentResponse(...)
  ```

### Assertions

- Use `kotlin.test` assertions (bundled with Kotlin stdlib)
- Use `assertIs<Type>()` for type checks
- Use `assertEquals()` for value equality
- Avoid raw `assert()` statements; be specific

### No Test Flakiness

- Avoid hardcoding timestamps; inject `Clock` and mock it in tests
- Don't sleep in tests unless testing async behavior
- Use `eventually()` or similar for eventual consistency tests (future)

## Error Handling

### Validation

- Validate input at API boundary (request deserialization and contract checks)
- Throw `IllegalArgumentException` for validation failures
- Provide clear error messages:

  ```kotlin
  require(request.amount.toDouble() > 0) { "Amount must be positive, got: ${request.amount}" }
  ```

### Exceptions

- Use checked exceptions sparingly (Java anti-pattern; avoid in Kotlin)
- Use sealed classes or sealed interfaces for result types:

  ```kotlin
  sealed class CreatePaymentResult {
      data class Created(val payment: PaymentResponse) : CreatePaymentResult()
      data class Duplicate(val payment: PaymentResponse) : CreatePaymentResult()
      data class ValidationError(val errors: Map<String, String>) : CreatePaymentResult()
  }
  ```

### Logging Errors

- Log with correlation ID for traceability
- Log error category, not full stack trace (unless unrecoverable)
- Never log sensitive data (passwords, full card numbers, tokens)

## API Design

### REST Endpoints

- Use standard HTTP methods: GET (read), POST (create), PUT (replace), DELETE (remove)
- Use resource-oriented URLs: `/payments`, `/payments/{id}`, `/ledger-entries`
- Return appropriate status codes:
  - 200 OK: Successful GET or replay
  - 201 CREATED: Resource created
  - 204 NO CONTENT: Success with no response body
  - 400 BAD REQUEST: Client error (validation)
  - 404 NOT FOUND: Resource not found
  - 409 CONFLICT: Business logic conflict (e.g., duplicate key)
  - 500 INTERNAL SERVER ERROR: Unexpected failure

### Request/Response

- Use JSON for request/response bodies
- Use ISO 8601 for dates/times: `2026-05-19T14:30:00Z`
- Use consistent naming: camelCase for JSON keys
- Include metadata in responses (status, timestamp, correlation ID)

### Error Responses

- Structured error format:

  ```json
  {
    "code": "validation_error",
    "message": "Payment request invalid",
    "details": {
      "amount": "Must be positive"
    }
  }
  ```

### Idempotency

- Support idempotency keys for creation endpoints (POST requests)
- Store idempotency key and return cached response on duplicate
- Include `Idempotent-Replay: true` header on replayed responses

## Dependency Management

### Adding Dependencies

1. Add to `gradle/libs.versions.toml` under appropriate section (version)
2. Add to module's `build.gradle.kts` under `dependencies` block
3. Test for compatibility (run build, tests)
4. Document why the dependency is needed (comment or commit message)
5. Prefer libraries with active maintenance and broad adoption

### Version Updates

1. dependabot and renovate automatically create PRs for updates
2. Review PRs for:
   - Changelog: Breaking changes, bug fixes, deprecations
   - Dependency tree: New transitive dependencies
   - Security: CVEs fixed by the update
3. Approve patch/minor updates quickly; flag major updates for discussion

### Removing Unused Dependencies

- Run `./gradlew :module:dependencies` to inspect dependency tree
- Remove dependencies no longer used
- Keep transitive dependency versions aligned (don't duplicate versions)

## Documentation

### Code Comments

- Use KDoc for public APIs
- Include `@param`, `@return`, `@throws` tags
- Link to related documentation or ADRs

### Commit Messages

- Start with imperative verb: "Add", "Fix", "Refactor", "Document", etc.
- Format: `{verb} {what} {why if non-obvious}`
- Examples:
  - ✅ `Add idempotency key support to payment endpoint`
  - ✅ `Fix duplicate ledger entries on retry`
  - ✅ `Refactor payment repository to use prepared statements`
  - ❌ `Update stuff` (too vague)
  - ❌ `asdfghjk` (gibberish)

### Pull Request Descriptions

- Use the PR template in `.github/pull_request_template.md`
- Include:
  - What changed and why
  - Related issues (Closes #123)
  - Testing done
  - Breaking changes (if any)

### Documentation Files

- Keep README.md up-to-date with build and run instructions
- Update docs/ when adding features
- Link between docs (e.g., from README to RUNBOOK to ARCHITECTURE)
- Use code snippets in docs (copy/paste from actual code when possible)

## Security Practices

### Secrets Management

- Never commit secrets (passwords, API keys, tokens) to repository
- Use environment variables for runtime secrets
- Document expected environment variables in docs/SECURITY.md

### Input Validation

- Validate all incoming requests
- Use shared validation functions (Validation.kt)
- Reject requests with unrecognized fields (strict JSON parsing)

### SQL Injection Prevention

- Use prepared statements with parameter binding (never string concatenation)
- Validate all input before passing to SQL

### Sensitive Data

- Never log passwords, tokens, full card numbers
- Log only error categories, not full exception messages
- Include correlation IDs for audit trails

## Performance Practices

### Database

- Use prepared statements (faster than string concatenation)
- Add indexes for frequently-queried columns
- Avoid N+1 query patterns (load all related data in one query)
- Use batch operations for bulk inserts/updates

### Caching (Future)

- Cache computed values (e.g., currency exchange rates) locally
- Invalidate cache on updates
- Document cache strategy and TTL

### Metrics & Monitoring

- Track request latency (percentiles: p50, p95, p99)
- Track error rates by endpoint
- Track database connection pool saturation
- Use correlation IDs for distributed tracing

## Development Environment

### Local Setup

- Java 21 (managed by Gradle wrapper)
- Docker (for Postgres and local stack testing)
- IntelliJ IDEA or VS Code with Kotlin plugin recommended
- Optional: direnv for environment variable management

### IDE Configuration

- Enable "Analyze on the fly" for detekt
- Enable "Reformat on save" for ktlint (optional)
- Configure EditorConfig: `.editorconfig` should be auto-loaded

### Useful Commands

- `./gradlew clean qualityCheck` - Full validation
- `./gradlew :module:tasks` - List available tasks for a module
- `./gradlew :module:dependencies` - Inspect dependency tree
- `make help` - Makefile targets

## Continuous Integration

### Required Checks (CI Pipeline)

- ✅ Lint (ktlint)
- ✅ Analysis (detekt)
- ✅ Tests (unit + integration)
- ✅ Coverage (kover report generated)
- ✅ SBOM (CycloneDX generated)

### Before Pushing

- Run locally: `make validate` or `./gradlew clean qualityCheck`
- Review changes: `git diff`
- Ensure tests pass: `make test`

### Merge Requirements

- All CI checks must pass
- Pull request must be reviewed and approved
- No merge conflicts
- Commit history should be clean (squash if many small commits)

## Future Enhancements

- [ ] SAST integration (CodeQL, semgrep)
- [ ] Dependency lockfiles (gradle.lockfile)
- [ ] Container image signing (cosign)
- [ ] API versioning strategy documentation
- [ ] GraphQL/gRPC architectural review
- [ ] Performance profiling baseline
- [ ] Load testing baselines
