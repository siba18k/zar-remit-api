# ZAR-Remit API

A cross-border remittance and wallet REST API built with **Java 21**, **Spring Boot 4**, **Spring Data JPA**, and **Flyway / PostgreSQL**. Built in modules to learn Java backend engineering, relational database design, concurrency safety, Docker, and payment-API security, with automated tests at every step.

> **Status: Module 2 of 5 complete.** PostgreSQL-first Flyway SQL migrations, Spring Data JPA persistence, ZAR cross-border FX quotes, idempotent wallet & remittance transfers, deadlock-free pessimistic row locking, and multi-threaded concurrency tests.

## Roadmap

| Module | Focus | Status |
| --- | --- | --- |
| 1 | Java 21 + Spring Boot layered REST API (wallets, deposits, withdrawals) | Done |
| 2 | PostgreSQL + Flyway migrations, idempotent transfers, ZAR FX quotes, row locking | Done |
| 3 | Signed payment webhooks (HMAC-SHA256) + OpenAPI / Swagger UI | Next |
| 4 | Multi-stage Dockerfile, Docker Compose (app + PostgreSQL 16), GitHub Actions CI | Planned |
| 5 | GitHub publish, interview readiness & CV update | Planned |

## Architecture

```
HTTP  ->  WalletController / TransferController / FxController  (Presentation + @Valid)
      ->  WalletService / TransferService / FxQuoteService       (Business Logic + @Transactional)
      ->  WalletRepository / TransferRepository                  (Spring Data JPA + PESSIMISTIC_WRITE)
      ->  Flyway V1__init.sql -> PostgreSQL (or H2 PostgreSQL mode locally)
```

## API (v1)

### Wallets
| Method | Endpoint | Description | Success |
| --- | --- | --- | --- |
| POST | `/api/v1/wallets` | Create a ZAR wallet | 201 + `Location` |
| GET | `/api/v1/wallets` | List wallets | 200 |
| GET | `/api/v1/wallets/{id}` | Get one wallet | 200 |
| POST | `/api/v1/wallets/{id}/deposits` | Deposit `{ "amount": 100.00 }` | 200 |
| POST | `/api/v1/wallets/{id}/withdrawals` | Withdraw `{ "amount": 50.00 }` | 200 |

### FX Quotes & Transfers (Idempotent)
| Method | Endpoint | Description | Success |
| --- | --- | --- | --- |
| GET | `/api/v1/fx/rates` | List supported remittance corridors (`USD`, `ZWL`, `MWK`, `KES`, `NGN`) | 200 |
| GET | `/api/v1/fx/quotes?amountZar=1000.00&to=USD` | Get ZAR cross-border FX + fee quote | 200 |
| POST | `/api/v1/transfers/wallet` | ZAR wallet-to-wallet transfer (requires `Idempotency-Key` header) | 201 (or 200 on replay) |
| POST | `/api/v1/transfers/remittance` | Cross-border remittance debiting principal + fee (requires `Idempotency-Key`) | 201 (or 200 on replay) |
| GET | `/api/v1/transfers/{id}` | Fetch one transfer receipt | 200 |
| GET | `/api/v1/wallets/{walletId}/transfers` | Wallet transfer statement (newest first) | 200 |
| GET | `/actuator/health` | Health check | 200 |

Errors use RFC 9457 Problem Details: `400` validation/missing header, `404` not found, `409` duplicate phone or idempotency payload conflict, `422` insufficient funds.

## Run locally

Requires JDK 21. Maven is downloaded automatically by the wrapper.

```powershell
.\mvnw.cmd test                                         # run full unit, integration & concurrency suite
.\mvnw.cmd spring-boot:run                              # default local profile (H2 in PostgreSQL mode)
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=postgres  # real PostgreSQL 16 (uses DB_URL/DB_USERNAME/DB_PASSWORD)
```
