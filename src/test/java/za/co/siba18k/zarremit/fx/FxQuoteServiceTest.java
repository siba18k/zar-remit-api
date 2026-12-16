package za.co.siba18k.zarremit.fx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** Unit tests for FX conversion math and tiered remittance fees. */
class FxQuoteServiceTest {

    private final FxQuoteService service = new FxQuoteService();

    @Test
    void quotesUsdRemittanceWithPercentageFee() {
        FxQuote quote = service.quote(new BigDecimal("1000.00"), "usd");

        assertThat(quote.sourceCurrency()).isEqualTo("ZAR");
        assertThat(quote.targetCurrency()).isEqualTo("USD");
        assertThat(quote.feeZar()).isEqualByComparingTo("25.00");       // 2.5% of R1000
        assertThat(quote.totalDebitZar()).isEqualByComparingTo("1025.00");
        assertThat(quote.exchangeRate()).isEqualByComparingTo("0.055000");
        assertThat(quote.targetAmount()).isEqualByComparingTo("55.00");
    }

    @Test
    void enforcesMinimumFeeOnSmallRemittances() {
        FxQuote quote = service.quote(new BigDecimal("100.00"), "KES");

        assertThat(quote.feeZar()).isEqualByComparingTo("15.00");       // 2.5% would be R2.50 -> floored to R15
        assertThat(quote.totalDebitZar()).isEqualByComparingTo("115.00");
        assertThat(quote.targetAmount()).isEqualByComparingTo("710.00");
    }

    @Test
    void capsFeeOnLargeRemittances() {
        FxQuote quote = service.quote(new BigDecimal("20000.00"), "MWK");

        assertThat(quote.feeZar()).isEqualByComparingTo("250.00");      // 2.5% would be R500 -> capped at R250
        assertThat(quote.totalDebitZar()).isEqualByComparingTo("20250.00");
    }

    @Test
    void rejectsUnsupportedCurrency() {
        assertThatThrownBy(() -> service.quote(new BigDecimal("500.00"), "BTC"))
                .isInstanceOf(UnsupportedCurrencyException.class)
                .hasMessageContaining("USD");
    }
}
