package za.co.siba18k.zarremit.webhook;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Computes and verifies HMAC-SHA256 webhook signatures over the exact raw HTTP body bytes.
 *
 * Security best practices demonstrated here:
 *  1. Sign raw bytes, NOT re-serialised JSON (key order or whitespace changes would break HMAC).
 *  2. Compare digests with {@link MessageDigest#isEqual(byte[], byte[])} (constant-time) to
 *     prevent timing side-channel attacks.
 */
@Component
public class HmacSignatureVerifier {

    private static final String ALGORITHM = "HmacSHA256";
    private final byte[] secretBytes;

    public HmacSignatureVerifier(@Value("${zarremit.webhook.secret}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("zarremit.webhook.secret must be configured");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String sign(String rawPayload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, ALGORITHM));
            byte[] digest = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256", ex);
        }
    }

    public void verifyOrThrow(String rawPayload, String providedSignature) {
        if (providedSignature == null || providedSignature.isBlank()) {
            throw new InvalidWebhookSignatureException("Missing X-Webhook-Signature header");
        }
        String normalised = providedSignature.trim();
        if (normalised.startsWith("sha256=")) {
            normalised = normalised.substring("sha256=".length());
        }
        String expected = sign(rawPayload);
        boolean valid = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                normalised.toLowerCase().getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new InvalidWebhookSignatureException("Invalid X-Webhook-Signature");
        }
    }
}
