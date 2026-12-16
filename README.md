# ZAR-Remit API

A production-style **Cross-Border Remittance, ZAR Wallet & Signed Payment Webhook REST API** built with **Java 21**, **Spring Boot 4**, **Spring Data JPA**, **PostgreSQL 16**, **Flyway**, **OpenAPI / Swagger UI**, and **Docker**.

## Architecture

```
HTTP / Swagger UI
   │
   ▼
Controllers   (WalletController, TransferController, FxController, PaymentWebhookController)
   │           Bean Validation (@Valid) + RFC 9457 Problem Details (GlobalExceptionHandler)
   ▼
Services      (WalletService, TransferService, FxQuoteService, PaymentWebhookService)
   │           @Transactional + Idempotency-Key replay + HMAC-SHA256 verification
   ▼
Repositories  (Spring Data JPA + @Lock(PESSIMISTIC_WRITE) / SELECT ... FOR UPDATE)
   │           Deterministic ascending-UUID lock ordering prevents deadlocks
   ▼
PostgreSQL 16 (Flyway SQL migrations V1__init.sql + V2__payment_webhooks.sql, ddl-auto=validate)
```

## Key Fintech Engineering Patterns
- **Exact Money Math:** `BigDecimal` + `RoundingMode.HALF_EVEN` (banker's rounding) paired with SQL `NUMERIC(19, 2)` and `CHECK (balance >= 0)`.
- **Idempotency Keys:** `POST /api/v1/transfers/wallet` and `POST /api/v1/transfers/remittance` require an `Idempotency-Key` header backed by a `UNIQUE` SQL constraint — identical retries return `200 OK` (`Idempotent-Replayed: true`) with zero double-charging; mismatched payloads fail with `409 Conflict`.
- **Concurrency & Deadlock Safety:** `SELECT ... FOR UPDATE` row locks prevent concurrent withdrawal race conditions; wallet-to-wallet transfers always acquire locks in ascending UUID order so simultaneous `A → B` and `B → A` transfers cannot deadlock.
- **Signed Payment Webhooks (PayFast / Hello Pay Style):** `POST /api/v1/webhooks/payments` verifies **HMAC-SHA256** signatures over raw request bytes using constant-time `MessageDigest.isEqual`, rejects forged/tampered payloads (`401`), and deduplicates gateway retries by `eventId`.
- **Docker & Dual-DB CI:** Multi-stage Alpine `Dockerfile` (non-root user + `/actuator/health` check), `docker-compose.yml` (API + PostgreSQL 16), and GitHub Actions CI running the full test suite against both H2-PostgreSQL mode and **real PostgreSQL 16**, followed by a live Docker Compose smoke test.

## API Endpoints (v1)

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/v1/wallets` | Create a ZAR wallet (normalises SA mobile numbers to `+27...`) |
| `GET` | `/api/v1/wallets` | List wallets |
| `GET` | `/api/v1/wallets/{id}` | Fetch one wallet |
| `POST` | `/api/v1/wallets/{id}/deposits` | Deposit ZAR (row-locked) |
| `POST` | `/api/v1/wallets/{id}/withdrawals` | Withdraw ZAR (row-locked, overdraft → `422`) |
| `GET` | `/api/v1/fx/rates` | Supported cross-border corridors (`USD`, `ZWL`, `MWK`, `KES`, `NGN`) |
| `GET` | `/api/v1/fx/quotes?amountZar=1000.00&to=USD` | ZAR cross-border FX + tiered fee quote |
| `POST` | `/api/v1/transfers/wallet` | Idempotent ZAR wallet-to-wallet transfer (`Idempotency-Key` header) |
| `POST` | `/api/v1/transfers/remittance` | Idempotent cross-border remittance debiting principal + fee |
| `GET` | `/api/v1/transfers/{id}` | Fetch transfer receipt |
| `GET` | `/api/v1/wallets/{walletId}/transfers` | Wallet transfer statement (newest first) |
| `POST` | `/api/v1/webhooks/payments` | Signed HMAC-SHA256 payment webhook (`X-Webhook-Signature` header) |
| `GET` | `/api/v1/wallets/{walletId}/webhooks` | Wallet webhook audit trail |
| `GET` | `/swagger-ui.html` | Interactive Swagger / OpenAPI 3 UI |
| `GET` | `/actuator/health` | Container & readiness health probe |

## Run Locally

### Without Docker (JDK 21 only — uses H2 in PostgreSQL mode)
```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
# Swagger UI: http://localhost:8080/swagger-ui.html
```

### With Docker Compose (API + PostgreSQL 16)
```bash
docker compose up --build
# Swagger UI: http://localhost:8080/swagger-ui.html
```
