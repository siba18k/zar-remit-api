package za.co.siba18k.zarremit.webhook;

/** Thrown when a webhook's X-Webhook-Signature header is missing or does not match HMAC-SHA256. Mapped to 401. */
public class InvalidWebhookSignatureException extends RuntimeException {

    public InvalidWebhookSignatureException(String message) {
        super(message);
    }
}
