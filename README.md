# ledger-service

A small banking ledger built with Java 21 and Spring Boot. It focuses on the parts of a banking backend that are easy to get wrong: exact money arithmetic, balanced double-entry postings, safe retries and concurrent balance updates.

## Roadmap

- [x] Accounts with exact decimal balances
- [x] Transfers using double-entry bookkeeping
- [x] Idempotency keys so a retried transfer is applied only once
- [x] Concurrency-safe balance updates
- [x] Integration tests with JUnit 5 and Testcontainers

## Design decisions

- **Money is never a double.** Amounts are `BigDecimal` in Java and `NUMERIC(19, 4)` in PostgreSQL, and they travel as JSON strings (`"30.50"`) so clients can't lose precision.
- **No silent rounding.** Amounts are formatted with `RoundingMode.UNNECESSARY`, so a balance with more decimals than its currency allows fails loudly instead of being rounded away.
- **Money doesn't appear from nowhere.** Accounts open at zero, and there's no balance setter. Balances change only through postings.
- **Double-entry bookkeeping.** Every transfer writes two entries with signed amounts (`-30.50` and `+30.50`), so the entries of each transfer sum to zero. A transfer can only be built balanced, because only `Transfer` can create entries.
- **Deposits come from a settlement account.** Each currency has one settlement account, the bank's side of the books. A deposit is a transfer from it, so it goes negative and the trial balance per currency stays at zero.
- **Customer accounts can't go negative.** This is checked in Java for a clean error and by a database `CHECK` as the last line of defense.
- **Entries are never updated or deleted.** A mistake is corrected with a reversing transfer, which keeps the audit trail intact. `accounts.balance` is a cached sum of the entries, and reconciliation queries check that the two agree.
- **400 vs 422.** A malformed request (bad JSON, an amount like `"abc"`) is a 400. A well-formed request that breaks a business rule (insufficient funds, currency mismatch, too many decimals) is a 422.
- **Retries never move money twice.** Deposits and transfers require an `Idempotency-Key` header. The key is stored in the same transaction as the postings, so a retry with the same key gets the original transfer back instead of a new one. The same key with a different request is a 422, and two identical requests racing each other get one 201 and one 409.
- **Concurrent transfers can't lose money.** Accounts are read with `SELECT ... FOR UPDATE`, so a second transfer on the same account waits for the first and sees its committed balance. Locks are taken in id order, with the settlement account last, so two transfers can't deadlock.
- **Explicit currencies.** Every account has an ISO 4217 currency, and only GHS, USD and EUR are supported.
- **App-generated UUIDv7 ids.** IDs are time-ordered, which keeps primary-key index inserts sequential, and they're known before the insert.
- **The schema belongs to migrations.** Flyway creates the schema, and Hibernate only validates against it (`ddl-auto: validate`).
- **BCE package layout.** Code is grouped by business component, then by boundary, control and entity.

## Tech stack

Java 21, Spring Boot 4.2, Spring Data JPA, PostgreSQL 17, Flyway, springdoc-openapi (Swagger UI), Docker Compose, Testcontainers, Maven.

## Running locally

You need Java 21 and Docker running.

```bash
./mvnw spring-boot:run   # starts PostgreSQL from compose.yaml automatically
./mvnw test              # runs against a throwaway PostgreSQL container
```

Swagger UI: http://localhost:8081/swagger-ui.html

## Tests

`./mvnw test` runs unit tests and integration tests against a real PostgreSQL 17 in Docker, so database constraints and row locks are tested for real instead of mocked.

- **Unit tests** cover amount formatting and balanced transfers, with no Spring or database.
- **HTTP tests** cover deposits, transfers, error responses (400, 404, 422) and idempotent retries.
- **Concurrency tests** fire simultaneous transfers and check that balances can't be lost, overdrawn or deadlocked.
- **Every integration test ends with the reconciliation checks:** each transfer sums to zero, each currency's trial balance is zero, and no account balance has drifted from its entries.

## API

| Method | Path | Description |
|---|---|---|
| POST | `/accounts` | Open an account with a zero balance |
| GET | `/accounts/{id}` | Get an account and its balance |
| POST | `/accounts/{accountId}/deposits` | Deposit money from the settlement account (needs `Idempotency-Key`) |
| POST | `/transfers` | Move money between two customer accounts (needs `Idempotency-Key`) |
| GET | `/transfers/{id}` | Get a transfer with its entries |

```bash
# open an account
curl -i -X POST localhost:8081/accounts \
  -H 'Content-Type: application/json' -d '{"currency":"GHS"}'

# deposit into it
curl -i -X POST localhost:8081/accounts/<accountId>/deposits \
  -H 'Content-Type: application/json' -H 'Idempotency-Key: dep-1' -d '{"amount":"100.00","currency":"GHS"}'

# a retry with the same key returns the same transfer, the money moves once

# transfer to another account
curl -i -X POST localhost:8081/transfers \
  -H 'Content-Type: application/json' -H 'Idempotency-Key: tr-1' \
  -d '{"fromAccountId":"<fromId>","toAccountId":"<toId>","amount":"30.50","currency":"GHS"}'
```

Errors come back as RFC 9457 problem details.