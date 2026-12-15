package za.co.siba18k.zarremit.wallet;

/** Thrown when a phone number already has a wallet. Mapped to HTTP 409. */
public class DuplicateWalletException extends RuntimeException {

    public DuplicateWalletException(String phoneNumber) {
        super("A wallet already exists for %s".formatted(phoneNumber));
    }
}
