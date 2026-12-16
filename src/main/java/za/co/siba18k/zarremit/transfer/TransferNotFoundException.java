package za.co.siba18k.zarremit.transfer;

import java.util.UUID;

/** Thrown when no transfer exists for an ID. Mapped to HTTP 404. */
public class TransferNotFoundException extends RuntimeException {

    public TransferNotFoundException(UUID transferId) {
        super("Transfer %s was not found".formatted(transferId));
    }
}
