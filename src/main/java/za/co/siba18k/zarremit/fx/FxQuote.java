package za.co.siba18k.zarremit.fx;

import java.math.BigDecimal;
import java.time.Instant;

/** Immutable ZAR cross-border remittance quote. */
public record FxQuote(
        String sourceCurrency,
        String targetCurrency,
        BigDecimal sourceAmountZar,
        BigDecimal feeZar,
        BigDecimal totalDebitZar,
        BigDecimal exchangeRate,
        BigDecimal targetAmount,
        Instant quotedAt) {
}
