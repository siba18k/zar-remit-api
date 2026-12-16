-- V1__init.sql
-- PostgreSQL-first schema (also compatible with H2 PostgreSQL mode for zero-Docker local dev).
-- Follows Postgres best practices: UUID keys, NUMERIC for exact money math,
-- TIMESTAMP WITH TIME ZONE, CHECK constraints, and explicit foreign-key indexes.

CREATE TABLE wallets (
    id           UUID PRIMARY KEY,
    owner_name   TEXT NOT NULL,
    phone_number TEXT NOT NULL UNIQUE,
    currency     TEXT NOT NULL DEFAULT 'ZAR' CHECK (currency = 'ZAR'),
    balance      NUMERIC(19, 2) NOT NULL DEFAULT 0.00 CHECK (balance >= 0),
    version      BIGINT NOT NULL DEFAULT 0,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE transfers (
    id                    UUID PRIMARY KEY,
    idempotency_key       TEXT NOT NULL UNIQUE,
    source_wallet_id      UUID NOT NULL REFERENCES wallets(id),
    destination_wallet_id UUID REFERENCES wallets(id),
    transfer_type         TEXT NOT NULL CHECK (transfer_type IN ('WALLET_TRANSFER', 'REMITTANCE')),
    source_currency       TEXT NOT NULL CHECK (source_currency = 'ZAR'),
    target_currency       TEXT NOT NULL CHECK (target_currency IN ('ZAR', 'USD', 'ZWL', 'MWK', 'KES', 'NGN')),
    source_amount         NUMERIC(19, 2) NOT NULL CHECK (source_amount > 0),
    fee_amount            NUMERIC(19, 2) NOT NULL CHECK (fee_amount >= 0),
    exchange_rate         NUMERIC(12, 6) NOT NULL CHECK (exchange_rate > 0),
    target_amount         NUMERIC(19, 2) NOT NULL CHECK (target_amount > 0),
    recipient_name        TEXT,
    recipient_phone       TEXT,
    status                TEXT NOT NULL CHECK (status IN ('COMPLETED', 'FAILED')),
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Postgres does not auto-index foreign keys; composite indexes make wallet statements fast.
CREATE INDEX idx_transfers_source_wallet ON transfers (source_wallet_id, created_at DESC);
CREATE INDEX idx_transfers_dest_wallet   ON transfers (destination_wallet_id, created_at DESC);
