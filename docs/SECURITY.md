# Security Baseline

This document outlines the security controls and practices required for the kotlin-demo fintech starter.

## Required Controls

- [x] Dependency update automation (dependabot, renovate)
- [x] SBOM generation (CycloneDX)
- [ ] Secret scanning in CI (gitleaks or GitHub native)
- [ ] Container image scanning
- [x] No secrets in repository (enforced via .gitignore and pre-commit hooks)
- [x] Encrypted transport (TLS assumed in production)
- [x] Audit logging for sensitive operations (correlation IDs, request logging)

## Kotlin/JVM-Specific Notes

### Serialization

- Use `kotlinx.serialization` instead of Jackson for all JSON handling.
- Disable polymorphic deserialization unless explicitly required and validated.
- Test all JSON parsing paths with untrusted input.

### Input Validation

- All incoming payment requests are validated via shared `Validation.kt` helpers.
- Monetary amounts, account IDs, currency codes are validated at the contract layer.
- Idempotency keys are validated (16-128 characters, non-blank).
- Reject requests with unrecognized JSON fields at deserialization boundary.

### Null Safety

- Treat Java platform types as nullable unless explicitly annotated or proven otherwise.
- Use Kotlin's null-safety features consistently.

### JDBC & SQL

- All repository queries use prepared statements with parameter binding.
- No string concatenation in SQL queries.
- Validate all input before passing to database queries.

### Passwords & Credentials

- Database credentials are read from environment variables (DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD).
- Never log full credentials; log only connection pool status and error categories.
- Use strong connection pool isolation (HikariCP with separate pool per datasource).

## Sensitive Data

**Never log:**

- Passwords or tokens
- API keys
- Full bank account numbers
- Full card numbers
- Raw KYC documents
- Personal identifiers (SSN, national ID) unless explicitly approved

**Always log (with care):**

- Correlation IDs (for tracing)
- HTTP method and path
- HTTP status code
- Request/response sizes
- Error categories (not full exception messages)

## Dependency Management

### Manual Review

- Review dependency updates weekly or on-demand.
- Prioritize security patches (CVEs).
- Keep Java version current (21 or later).

### Automated Scanning

- dependabot automatically creates PRs for updates.
- renovate can be enabled as an alternative or complement.
- SBOM is generated at build time for supply-chain visibility.

### Build-Time Scanning (Future)

- Integrate SAST (static analysis) tools (e.g., semgrep, CodeQL).
- Fail builds on high-severity findings.

## Network Security

### TLS / Encrypted Transport

- Assume all production traffic is encrypted via reverse proxy or load balancer.
- Kubernetes Ingress terminates TLS before routing to service.
- Internal pod-to-pod traffic is unencrypted but assumed to be within a private cluster network.

### Database Connections

- PostgreSQL connection uses TCP with plaintext password auth (standard in development).
- In production, use SSL/TLS connection pooling (HikariCP supports `sslmode=require`).

## Deployment Security

### Container Image

- No secrets hardcoded in Dockerfile or image layers.
- Multi-stage build: compile stage is separate from runtime stage.
- Runtime image uses minimal JRE (temurin base image).
- Image is scanned for vulnerabilities before push (future integration).

### Kubernetes (Helm)

- Database credentials are stored in Kubernetes Secrets, not ConfigMaps.
- Pod security policies restrict privileged containers.
- RBAC limits service account permissions.
- Network policies restrict pod-to-pod communication (future).

## Audit & Compliance

### Request Logging

- All HTTP requests are logged with correlation ID, method, path, status, and latency.
- Logs are written to stdout for centralized log aggregation (Kubernetes standard).

### Payment Lifecycle

- All payment state transitions are immutable and stored with timestamps.
- Ledger entries record debit/credit sides atomically.
- Idempotency keys are persisted to prevent duplicate processing.

### Incident Response

- In case of suspected compromise:
  1. Rotate credentials immediately.
  2. Inspect logs for unauthorized access patterns (unusual correlation IDs, high error rates).
  3. Review recent deployments and dependency changes.
  4. Notify stakeholders and implement incident mitigation.

## Future Work

- Threat modeling exercise
- Security test suite (injection, tampering, privilege escalation)
- SAST integration (CodeQL, semgrep)
- Dependency lockfiles (gradle.lockfile)
- Container image signing (cosign)
- Artifact signing (keyless signing with Sigstore)
- Runtime policy enforcement (Falco, AppArmor)
- Secrets rotation automation
- Encrypted database connections in production templates
