package za.co.siba18k.zarremit.webhook;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Pure unit tests for HMAC-SHA256 webhook signature verification. */
class HmacSignatureVerifierTest {

    private final HmacSignatureVerifier verifier = new HmacSignatureVerifier("super-secret-key");

    @Test
    void acceptsValidHexAndPrefixedSignatures() {
        String body = "{\"eventId\":\"evt_001\",\"amount\":250.00}";
        String sig = verifier.sign(body);

        assertThatCode(() -> verifier.verifyOrThrow(body, sig)).doesNotThrowAnyException();
        assertThatCode(() -> verifier.verifyOrThrow(body, "sha256=" + sig)).doesNotThrowAnyException();
    }

    @Test
    void rejectsTamperedPayload() {
        String original = "{\"eventId\":\"evt_001\",\"amount\":250.00}";
        String tampered = "{\"eventId\":\"evt_001\",\"amount\":25000.00}";
        String sig = verifier.sign(original);

        assertThatThrownBy(() -> verifier.verifyOrThrow(tampered, sig))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void rejectsMissingOrWrongSecretSignature() {
        String body = "{\"eventId\":\"evt_001\"}";
        String wrongSig = new HmacSignatureVerifier("wrong-secret").sign(body);

        assertThatThrownBy(() -> verifier.verifyOrThrow(body, null))
                .isInstanceOf(InvalidWebhookSignatureException.class);
        assertThatThrownBy(() -> verifier.verifyOrThrow(body, wrongSig))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }
}
