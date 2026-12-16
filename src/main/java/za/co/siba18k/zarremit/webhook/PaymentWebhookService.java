package za.co.siba18k.zarremit.webhook;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import za.co.siba18k.zarremit.wallet.Wallet;
import za.co.siba18k.zarremit.wallet.WalletNotFoundException;
import za.co.siba18k.zarremit.wallet.WalletRepository;
import za.co.siba18k.zarremit.webhook.PaymentWebhookDtos.PaymentWebhookPayload;
import za.co.siba18k.zarremit.webhook.PaymentWebhookDtos.WebhookReceipt;

/**
 * Verifies, deduplicates, and settles signed payment-gateway webhooks atomically.
 *
 * Flow:
 *  1. Verify HMAC-SHA256 signature over raw body bytes (rejects forged/tampered calls with 401).
 *  2. Parse & Bean-validate JSON payload.
 *  3. Check eventId uniqueness: repeated gateway deliveries return 200 without double-crediting.
 *  4. Lock wallet row (FOR UPDATE), credit on DEPOSIT_SETTLED, and record audit trail atomically.
 */
@Service
public class PaymentWebhookService {

    private final HmacSignatureVerifier signatureVerifier;
    private final PaymentWebhookRepository webhookRepository;
    private final WalletRepository walletRepository;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public PaymentWebhookService(
            HmacSignatureVerifier signatureVerifier,
            PaymentWebhookRepository webhookRepository,
            WalletRepository walletRepository,
            ObjectMapper objectMapper,
            Validator validator) {
        this.signatureVerifier = signatureVerifier;
        this.webhookRepository = webhookRepository;
        this.walletRepository = walletRepository;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Transactional
    public WebhookReceipt process(String rawBody, String signatureHeader) {
        signatureVerifier.verifyOrThrow(rawBody, signatureHeader);

        PaymentWebhookPayload payload = parseAndValidate(rawBody);
        String eventId = payload.eventId().trim();

        Optional<PaymentWebhook> existing = webhookRepository.findByEventId(eventId);
        if (existing.isPresent()) {
            return WebhookReceipt.from(existing.get(), true);
        }

        Wallet wallet = walletRepository.findByIdForUpdate(payload.walletId())
                .orElseThrow(() -> new WalletNotFoundException(payload.walletId()));

        BigDecimal amount = payload.amount().setScale(2, RoundingMode.HALF_EVEN);
        PaymentWebhook.WebhookStatus status;
        if (payload.eventType() == PaymentWebhook.EventType.DEPOSIT_SETTLED) {
            wallet.deposit(amount);
            walletRepository.save(wallet);
            status = PaymentWebhook.WebhookStatus.PROCESSED;
        } else {
            status = PaymentWebhook.WebhookStatus.IGNORED_FAILED_EVENT;
        }

        PaymentWebhook saved = webhookRepository.save(new PaymentWebhook(
                eventId,
                payload.provider().trim(),
                payload.eventType(),
                wallet.getId(),
                amount,
                signatureHeader.trim(),
                status));
        return WebhookReceipt.from(saved, false);
    }

    @Transactional(readOnly = true)
    public List<WebhookReceipt> listForWallet(UUID walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }
        return webhookRepository.findByWalletIdOrderByReceivedAtDesc(walletId)
                .stream()
                .map(w -> WebhookReceipt.from(w, false))
                .toList();
    }

    private PaymentWebhookPayload parseAndValidate(String rawBody) {
        PaymentWebhookPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, PaymentWebhookPayload.class);
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("Malformed webhook JSON payload: " + ex.getOriginalMessage());
        }
        Set<ConstraintViolation<PaymentWebhookPayload>> violations = validator.validate(payload);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return payload;
    }
}
