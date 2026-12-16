package za.co.siba18k.zarremit.transfer;

/** Thrown when an Idempotency-Key is reused with different transfer parameters. Mapped to HTTP 409. */
public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(String idempotencyKey) {
        super("Idempotency-Key '%s' was already used for a different transfer request".formatted(idempotencyKey));
    }
}
