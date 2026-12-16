package za.co.siba18k.zarremit.webhook;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.siba18k.zarremit.webhook.PaymentWebhookDtos.WebhookReceipt;

/**
 * Payment-gateway webhook ingestion endpoint (PayFast / Hello Pay style).
 *
 * Accepts the raw JSON string so HMAC-SHA256 is verified against the exact bytes signed
 * by the gateway, returning 200 OK on both initial processing and duplicate replays.
 */
@RestController
@RequestMapping("/api/v1")
public class PaymentWebhookController {

    private final PaymentWebhookService webhookService;

    public PaymentWebhookController(PaymentWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/webhooks/payments")
    public ResponseEntity<WebhookReceipt> receivePaymentWebhook(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @RequestBody String rawBody) {
        WebhookReceipt receipt = webhookService.process(rawBody, signature);
        return ResponseEntity.ok()
                .header("Webhook-Duplicate", String.valueOf(receipt.duplicate()))
                .body(receipt);
    }

    @GetMapping("/wallets/{walletId}/webhooks")
    public List<WebhookReceipt> listWalletWebhooks(@PathVariable UUID walletId) {
        return webhookService.listForWallet(walletId);
    }
}
