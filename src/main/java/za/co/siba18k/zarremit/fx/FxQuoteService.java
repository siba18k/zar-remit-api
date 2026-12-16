package za.co.siba18k.zarremit.fx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * Calculates ZAR cross-border remittance quotes using exact {@link BigDecimal} math.
 *
 * Corridors model common Southern/East/West African remittance routes out of South Africa:
 * USD, ZWL, MWK (Malawian Kwacha), KES (Kenyan Shilling), and NGN (Nigerian Naira).
 *
 * Fee policy: 2.5% of source ZAR amount, minimum R15.00, capped at R250.00.
 */
@Service
public class FxQuoteService {

    private static final BigDecimal FEE_RATE = new BigDecimal("0.025");
    private static final BigDecimal MIN_FEE_ZAR = new BigDecimal("15.00");
    private static final BigDecimal MAX_FEE_ZAR = new BigDecimal("250.00");

    /** Indicative demo rates per 1.00 ZAR (scale 6). */
    private static final Map<String, BigDecimal> RATES_FROM_ZAR = Map.of(
            "USD", new BigDecimal("0.055000"),
            "ZWL", new BigDecimal("1.450000"),
            "MWK", new BigDecimal("95.200000"),
            "KES", new BigDecimal("7.100000"),
            "NGN", new BigDecimal("84.500000"));

    public FxQuote quote(BigDecimal sourceAmountZar, String targetCurrency) {
        if (sourceAmountZar == null || sourceAmountZar.signum() <= 0) {
            throw new IllegalArgumentException("Source amount must be greater than zero");
        }
        String code = targetCurrency == null ? "" : targetCurrency.trim().toUpperCase(Locale.ROOT);
        BigDecimal rate = RATES_FROM_ZAR.get(code);
        if (rate == null) {
            throw new UnsupportedCurrencyException(code);
        }

        BigDecimal source = sourceAmountZar.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal fee = calculateFee(source);
        BigDecimal totalDebit = source.add(fee);
        BigDecimal targetAmount = source.multiply(rate).setScale(2, RoundingMode.HALF_EVEN);

        return new FxQuote("ZAR", code, source, fee, totalDebit, rate, targetAmount, Instant.now());
    }

    public Map<String, BigDecimal> supportedRates() {
        return RATES_FROM_ZAR;
    }

    static BigDecimal calculateFee(BigDecimal sourceAmountZar) {
        BigDecimal rawFee = sourceAmountZar.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_EVEN);
        if (rawFee.compareTo(MIN_FEE_ZAR) < 0) {
            return MIN_FEE_ZAR;
        }
        if (rawFee.compareTo(MAX_FEE_ZAR) > 0) {
            return MAX_FEE_ZAR;
        }
        return rawFee;
    }
}
