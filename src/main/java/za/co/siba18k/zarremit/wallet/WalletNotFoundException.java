package za.co.siba18k.zarremit.wallet;

import java.util.UUID;

/** Thrown when no wallet exists for an ID. Mapped to HTTP 404. */
public class WalletNotFoundException extends RuntimeException {

    public WalletNotFoundException(UUID walletId) {
        super("Wallet %s was not found".formatted(walletId));
    }
}
