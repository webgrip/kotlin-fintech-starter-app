# Runbook

This document provides operational guidance for running and troubleshooting the kotlin-demo fintech service.

## Service Health

### Health Check

```bash
curl http://localhost:8080/health
```

Expected response:

```json
{
  "status": "ok",
  "service": "kotlin-demo-server",
  "version": "1.0.0"
}
```

### Metrics

```bash
curl http://localhost:8080/metrics
```

Returns Prometheus-format metrics:

- `app_requests_total`: total HTTP requests handled
- `app_requests_by_path_total`: per-path request counts

### Readiness (Local Testing)

There is no explicit readiness endpoint yet. Check:

1. Server is running (health endpoint responds)
2. Database connection is working (create a test payment)
3. Metrics endpoint is accessible

## Common Issues

### Database Connection Failure

**Symptoms:**

- `createPayment` returns 500 error
- Server logs show `PSQLException` or `SQLException`
- Payment record not created

**Causes:**

1. PostgreSQL is not running
2. Connection pool is exhausted
3. Credentials are wrong (DATABASE_USERNAME, DATABASE_PASSWORD, DATABASE_URL)
4. Database `fintech` does not exist
5. Flyway migration failed

**Actions:**

1. Check PostgreSQL is running:

   ```bash
   docker ps | grep postgres
   # or
   psql -U fintech -d fintech -c "SELECT 1;"
   ```

2. Check credentials in environment:

   ```bash
   echo $DATABASE_URL $DATABASE_USERNAME
   ```

3. Check connection pool exhaustion:
   - Look for `Pool is at maximum capacity` in logs
   - Increase `DATABASE_POOL_SIZE` (default 10)
4. Check database exists:

   ```bash
   psql -U postgres -c "CREATE DATABASE fintech;"
   ```

5. Inspect Flyway migration:

   ```bash
   psql -U fintech -d fintech -c "SELECT * FROM flyway_schema_history;"
   ```

   If migration failed, read server logs for SQL error details.

### Duplicate Payment Issue

**Symptoms:**

- Same idempotency key returns 200 instead of 201 (replay)
- But the payment state is different than expected

**Actions:**

1. Retrieve the stored payment:

   ```bash
   curl http://localhost:8080/payments/{PAYMENT_ID}
   ```

2. Check if the stored payment's status and amount match what you expect
3. Search ledger entries for mismatches:

   ```bash
   psql -U fintech -d fintech -c "
     SELECT * FROM ledger_entries
     WHERE payment_id = '{PAYMENT_ID}'
     ORDER BY created_at;
   "
   ```

4. If ledger is unbalanced (debit != credit), there's a bug in the double-entry logic
5. If ledger is correct but payment details differ, check whether the client is sending the same payload or a different one

### High Latency or Timeouts

**Symptoms:**

- Payment creation takes > 1 second
- Client timeout errors (> 30s wait)
- CPU or memory spike in metrics

**Actions:**

1. Check database latency:

   ```bash
   psql -U fintech -d fintech -c "\timing on" -c "SELECT 1;"
   ```

2. Check connection pool saturation:
   - Look for `WARN: Hikari pool ...` in logs
   - Increase `DATABASE_POOL_SIZE`
3. Check JVM GC and memory:
   - Look for `GC overhead limit exceeded` in logs
   - Increase heap size (Gradle run, Docker container, Helm values)
4. Check active queries:

   ```bash
   psql -U fintech -d fintech -c "
     SELECT pid, query, state, state_change
     FROM pg_stat_activity
     WHERE state != 'idle';
   "
   ```

   If any query is stuck, kill it:

   ```bash
   psql -U fintech -d fintech -c "SELECT pg_terminate_backend({PID});"
   ```

5. Check recent changes:
   - Did you add new indexes?
   - Did you change query logic?
   - Are new dependencies loaded slowly?

### Payment State Inconsistency

**Symptoms:**

- Payment shows as AUTHORIZED but ledger is empty
- Multiple entries created for a single payment
- Status is neither AUTHORIZED, REQUESTED, nor DECLINED

**Actions:**

1. Query the payment:

   ```bash
   psql -U fintech -d fintech -c "
     SELECT id, debtor_account_id, creditor_account_id, status, created_at
     FROM payments
     WHERE id = '{ID}';
   "
   ```

2. Query ledger for that payment:

   ```bash
   psql -U fintech -d fintech -c "
     SELECT id, direction, amount, created_at
     FROM ledger_entries
     WHERE payment_id = '{ID}'
     ORDER BY created_at;
   "
   ```

3. Check server logs for that payment's correlation ID:
   - Find the correlation ID in the creation response or request headers
   - Grep logs: `grep {CORRELATION_ID} <logfile>`
   - Look for error messages or abort signals

### Migration Failures

**Symptoms:**

- Server fails to start with `org.flywaydb.core.api.FlywayException`
- Logs mention `Validate failed` or `pending migration`

**Actions:**

1. Stop the server
2. Inspect migration history:

   ```bash
   psql -U fintech -d fintech -c "SELECT * FROM flyway_schema_history;"
   ```

3. If the last migration shows `success=false`, it was partially applied:
   - Check the current schema:

     ```bash
     psql -U fintech -d fintech -c "
       SELECT tablename FROM pg_tables
       WHERE schemaname = 'public';
     "
     ```

   - Determine which tables were created and which are missing
   - Decide whether to restore from backup or apply a forward-fix migration
4. If the schema is corrupt, restore from backup:

   ```bash
   dropdb -U postgres fintech
   # restore from backup or re-initialize
   ```

5. Once schema is consistent, restart the server and let Flyway re-run migrations

### Correlation ID Not Appearing

**Symptoms:**

- `X-Correlation-Id` header missing from response
- Logs don't show correlation ID for request

**Actions:**

1. Check that the request includes the header (or let server generate one):

   ```bash
   curl -v -H "X-Correlation-Id: my-test-id" http://localhost:8080/health
   ```

2. Inspect response headers:

   ```bash
   curl -i http://localhost:8080/health
   ```

   Should include `X-Correlation-Id: <uuid or your-test-id>`
3. Check server logs for that correlation ID:

   ```bash
   docker logs <container> | grep "correlation"
   ```

4. If correlation ID is missing:
   - Restart server
   - Check that `RequestObservabilityPlugin` is installed in the Ktor module

## Local Development Workflow

### Start Full Stack

```bash
docker-compose up -d
# Wait for Postgres to be ready (check healthcheck)
./gradlew :server:run
```

### Verify Server Health

```bash
curl http://localhost:8080/health
curl http://localhost:8080/metrics
```

### Run Workbench Client

```bash
./gradlew :composeApp:run
```

### Inspect Database

```bash
docker exec -it kotlin-demo-postgres psql -U fintech -d fintech
# Inside psql:
\dt          # list tables
\d payments  # describe payments table
```

### Stop Full Stack

```bash
./gradlew :server:stop  # if running in background
docker-compose down
```

## Performance Tuning

### Connection Pool

- Default: `DATABASE_POOL_SIZE=10`
- If you see `Pool is at maximum capacity`:
  - Increase to 20 or 30
  - Check for connection leaks (connections not returned)

### Database Indexes

- Current schema has indexes on:
  - `payments(created_at, debtor_account_id, creditor_account_id)`
  - `ledger_entries(payment_id, account_id, created_at)`
- If search queries are slow, add more indexes:

  ```sql
  CREATE INDEX idx_payments_status_created ON payments(status, created_at DESC);
  ```

### JVM Heap

- Default: `-Xmx512m` (Gradle run)
- If seeing GC overhead:
  - Increase to `-Xmx1g`
  - Profile with `jmap` or JFR (Java Flight Recorder)

## Escalation

If you encounter an issue not covered here:

1. Gather logs: `docker logs kotlin-demo-app > logs.txt`
2. Gather schema dump: `pg_dump -U fintech fintech > schema.sql`
3. Gather metrics: `curl http://localhost:8080/metrics > metrics.txt`
4. Create an issue with logs, schema, and reproduction steps.
