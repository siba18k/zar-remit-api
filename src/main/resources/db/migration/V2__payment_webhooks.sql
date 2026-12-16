-- V2__payment_webhooks.sql
-- Stores incoming signed payment-gateway webhook deliveries for strict deduplication
-- and auditability (modeled after South African gateways like PayFast / Hello Pay).

CREATE TABLE payment_webhooks (
    id          UUID PRIMARY KEY,
    event_id    TEXT NOT NULL UNIQUE,
    provider    TEXT NOT NULL,
    event_type  TEXT NOT NULL CHECK (event_type IN ('DEPOSIT_SETTLED', 'DEPOSIT_FAILED')),
    wallet_id   UUID NOT NULL REFERENCES wallets(id),
    amount      NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    signature   TEXT NOT NULL,
    status      TEXT NOT NULL CHECK (status IN ('PROCESSED', 'IGNORED_FAILED_EVENT')),
    received_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_payment_webhooks_wallet ON payment_webhooks (wallet_id, received_at DESC);
