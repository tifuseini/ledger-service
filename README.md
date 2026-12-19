# ledger-service

A small banking ledger built with Java 21 and Spring Boot. It focuses on the parts of a banking backend that are easy to get wrong: exact money arithmetic, balanced double-entry postings, safe retries and concurrent balance updates.

## Roadmap

- [x] Accounts with exact decimal balances
- [ ] Transfers using double-entry bookkeeping (in progress)
- [ ] Idempotency keys so a retried transfer is applied only once
- [ ] Concurrency-safe balance updates
- [ ] Integration tests with JUnit 5 and Testcontainers

## Design decisions

- **Money is never a double.** Amounts are `BigDecimal` in Java and `NUMERIC(19, 4)` in PostgreSQL, and they travel as JSON strings (`"30.50"`) so clients can't lose precision.
- **No silent rounding.** Amounts are formatted with `RoundingMode.UNNECESSARY`, so a balance with more decimals than its currency allows fails loudly instead of being rounded away.
- **Money doesn't appear from nowhere.** Accounts open at zero, and there's no balance setter. Balances change only through postings.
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

## API

| Method | Path | Description |
|---|---|---|
| POST | `/accounts` | Open an account with a zero balance |
| GET | `/accounts/{id}` | Get an account and its balance |

```bash
curl -i -X POST localhost:8081/accounts \
  -H 'Content-Type: application/json' -d '{"currency":"GHS"}'
```

Errors come back as RFC 9457 problem details.