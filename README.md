# ZAR-Remit API

A cross-border remittance and wallet REST API built with **Java 21** and **Spring Boot 4**. I'm building it in modules to learn Java, PostgreSQL, Docker, and payment-API security, with a test at every step.

> **Status: Module 1 of 5 complete.** Wallet API, validation, error handling, 28 passing JUnit 5 tests.

## Roadmap

| Module | Focus | Status |
| --- | --- | --- |
| 1 | Java 21 + Spring Boot layered REST API (wallets, deposits, withdrawals) | Done |
| 2 | PostgreSQL + Flyway migrations, transfers with idempotency keys, ZAR FX quotes | Next |
| 3 | Signed payment webhooks (HMAC-SHA256) + OpenAPI / Swagger docs | Planned |
| 4 | Dockerfile, Docker Compose (app + PostgreSQL), GitHub Actions CI | Planned |
| 5 | Deployment and write-up | Planned |

## Architecture

```
HTTP  ->  WalletController   (Presentation: JSON in/out, validation)
      ->  WalletService      (Business Logic: rules, phone normalisation)
      ->  WalletRepository   (Data Access interface; in-memory now, PostgreSQL in Module 2)
          Wallet             (Domain entity: protects its own balance rules)
```

## API (v1)

| Method | Endpoint | Description | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/wallets` | Create a ZAR wallet | 201 + `Location` |
| GET | `/api/v1/wallets` | List wallets | 200 |
| GET | `/api/v1/wallets/{id}` | Get one wallet | 200 |
| POST | `/api/v1/wallets/{id}/deposits` | Deposit `{ "amount": 100.00 }` | 200 |
| POST | `/api/v1/wallets/{id}/withdrawals` | Withdraw `{ "amount": 50.00 }` | 200 |
| GET | `/actuator/health` | Health check | 200 |

Errors use the RFC 9457 Problem Details format: `400` validation, `404` not found, `409` duplicate phone, `422` insufficient funds.

## Run locally

Requires JDK 21. Maven is downloaded automatically by the wrapper.

```powershell
.\mvnw.cmd test             # run all tests
.\mvnw.cmd spring-boot:run  # start on http://localhost:8080
```

```powershell
# Create a wallet
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/wallets `
  -ContentType application/json -Body '{"ownerName":"Sibahle Dube","phoneNumber":"0658648283"}'
```

## Tests

- `WalletTest`: domain rules (exact BigDecimal maths, overdraft protection, banker's rounding)
- `WalletServiceTest`: business logic (duplicate phone detection, phone normalisation)
- `WalletControllerIntegrationTest`: full HTTP flow with MockMvc (status codes, JSON, validation errors)
