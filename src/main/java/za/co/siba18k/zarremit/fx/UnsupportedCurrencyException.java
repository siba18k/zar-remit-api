package za.co.siba18k.zarremit.fx;

/** Thrown when a requested payout currency corridor is not supported. Mapped to HTTP 400. */
public class UnsupportedCurrencyException extends RuntimeException {

    public UnsupportedCurrencyException(String currency) {
        super("Unsupported target currency '%s'. Supported corridors: USD, ZWL, MWK, KES, NGN".formatted(currency));
    }
}
