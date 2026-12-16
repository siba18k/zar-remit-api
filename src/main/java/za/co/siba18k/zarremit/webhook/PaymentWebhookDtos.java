package za.co.siba18k.zarremit.webhook;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTOs for incoming payment-gateway webhook events and responses. */
public final class PaymentWebhookDtos {

    private PaymentWebhookDtos() { }

    public record PaymentWebhookPayload(
            @NotBlank @Size(max = 100) String eventId,
            @NotBlank @Size(max = 40) String provider,
            @NotNull PaymentWebhook.EventType eventType,
            @NotNull UUID walletId,
            @NotNull
            @DecimalMin("0.01")
            @DecimalMax("50000.00")
            @Digits(integer = 7, fraction = 2)
            BigDecimal amount) { }

    public record WebhookReceipt(
            UUID id,
            String eventId,
            String provider,
            String eventType,
            UUID walletId,
            BigDecimal amount,
            String status,
            boolean duplicate,
            Instant receivedAt) {

        public static WebhookReceipt from(PaymentWebhook w, boolean duplicate) {
            return new WebhookReceipt(
                    w.getId(),
                    w.getEventId(),
                    w.getProvider(),
                    w.getEventType().name(),
                    w.getWalletId(),
                    w.getAmount(),
                    w.getStatus().name(),
                    duplicate,
                    w.getReceivedAt());
        }
    }
}
