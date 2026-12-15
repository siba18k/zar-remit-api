package za.co.siba18k.zarremit.wallet;

import java.math.BigDecimal;
import java.util.UUID;

/** Thrown when a withdrawal would take a wallet below zero. Mapped to HTTP 422. */
public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(UUID walletId, BigDecimal balance, BigDecimal requested) {
        super("Wallet %s has R%s but R%s was requested".formatted(walletId, balance, requested));
    }
}
