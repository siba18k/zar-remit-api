package za.co.siba18k.zarremit.webhook;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Immutable audit record of a verified payment-gateway webhook delivery. */
@Entity
@Table(name = "payment_webhooks")
public class PaymentWebhook {

    public enum EventType {
        DEPOSIT_SETTLED,
        DEPOSIT_FAILED
    }

    public enum WebhookStatus {
        PROCESSED,
        IGNORED_FAILED_EVENT
    }

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true, updatable = false)
    private String eventId;

    @Column(name = "provider", nullable = false, updatable = false)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, updatable = false)
    private EventType eventType;

    @Column(name = "wallet_id", nullable = false, updatable = false)
    private UUID walletId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(name = "signature", nullable = false, updatable = false)
    private String signature;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false)
    private WebhookStatus status;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    protected PaymentWebhook() {
    }

    public PaymentWebhook(
            String eventId,
            String provider,
            EventType eventType,
            UUID walletId,
            BigDecimal amount,
            String signature,
            WebhookStatus status) {
        this.id = UUID.randomUUID();
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.walletId = Objects.requireNonNull(walletId, "walletId");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.signature = Objects.requireNonNull(signature, "signature");
        this.status = Objects.requireNonNull(status, "status");
        this.receivedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getEventId() { return eventId; }
    public String getProvider() { return provider; }
    public EventType getEventType() { return eventType; }
    public UUID getWalletId() { return walletId; }
    public BigDecimal getAmount() { return amount; }
    public String getSignature() { return signature; }
    public WebhookStatus getStatus() { return status; }
    public Instant getReceivedAt() { return receivedAt; }
}
