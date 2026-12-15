package za.co.siba18k.zarremit.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Pure unit tests: no Spring, no HTTP. Runs in milliseconds (like your xUnit tests). */
class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet("Sibahle Dube", "+27658648283");
    }

    @Test
    @DisplayName("New wallet starts at R0.00 in ZAR")
    void newWalletStartsEmpty() {
        assertThat(wallet.getBalance()).isEqualByComparingTo("0.00");
        assertThat(wallet.getCurrency()).isEqualTo("ZAR");
        assertThat(wallet.getId()).isNotNull();
    }

    @Test
    void depositIncreasesBalance() {
        wallet.deposit(new BigDecimal("150.50"));
        wallet.deposit(new BigDecimal("49.50"));
        assertThat(wallet.getBalance()).isEqualByComparingTo("200.00");
    }

    @Test
    @DisplayName("BigDecimal avoids floating-point errors: 0.10 + 0.20 == 0.30")
    void moneyMathIsExact() {
        wallet.deposit(new BigDecimal("0.10"));
        wallet.deposit(new BigDecimal("0.20"));
        assertThat(wallet.getBalance()).isEqualTo(new BigDecimal("0.30"));
    }

    @Test
    void withdrawDecreasesBalance() {
        wallet.deposit(new BigDecimal("500.00"));
        wallet.withdraw(new BigDecimal("120.25"));
        assertThat(wallet.getBalance()).isEqualByComparingTo("379.75");
    }

    @Test
    void withdrawingExactBalanceLeavesZero() {
        wallet.deposit(new BigDecimal("100.00"));
        wallet.withdraw(new BigDecimal("100.00"));
        assertThat(wallet.getBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Overdraft is rejected and the balance is unchanged")
    void overdraftRejected() {
        wallet.deposit(new BigDecimal("50.00"));
        assertThatThrownBy(() -> wallet.withdraw(new BigDecimal("50.01")))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("R50.00")
                .hasMessageContaining("R50.01");
        assertThat(wallet.getBalance()).isEqualByComparingTo("50.00");
    }

    @ParameterizedTest(name = "rejects deposit of {0}")
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01"})
    void zeroOrNegativeDepositRejected(String amount) {
        assertThatThrownBy(() -> wallet.deposit(new BigDecimal(amount)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullAmountRejected() {
        assertThatThrownBy(() -> wallet.deposit(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.withdraw(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Amounts are rounded to cents with banker's rounding (HALF_EVEN)")
    void roundsToCents() {
        wallet.deposit(new BigDecimal("10.005")); // rounds to 10.00 (nearest even)
        wallet.deposit(new BigDecimal("10.015")); // rounds to 10.02 (nearest even)
        assertThat(wallet.getBalance()).isEqualTo(new BigDecimal("20.02"));
    }
}
