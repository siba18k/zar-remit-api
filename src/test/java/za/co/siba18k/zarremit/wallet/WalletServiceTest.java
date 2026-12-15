package za.co.siba18k.zarremit.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Service tests. Because WalletService takes its repository through the
 * constructor, we can create it with plain "new" here: no Spring container needed.
 */
class WalletServiceTest {

    private WalletService service;

    @BeforeEach
    void setUp() {
        service = new WalletService(new InMemoryWalletRepository());
    }

    @Test
    void createsWalletAndNormalisesLocalPhoneNumber() {
        Wallet wallet = service.createWallet("  Thandi Mokoena ", "082 123 4567");
        assertThat(wallet.getOwnerName()).isEqualTo("Thandi Mokoena");
        assertThat(wallet.getPhoneNumber()).isEqualTo("+27821234567");
        assertThat(service.getWallet(wallet.getId())).isSameAs(wallet);
    }

    @Test
    void rejectsDuplicatePhoneEvenInDifferentFormat() {
        service.createWallet("Thandi", "0821234567");
        assertThatThrownBy(() -> service.createWallet("Someone Else", "+27821234567"))
                .isInstanceOf(DuplicateWalletException.class);
    }

    @Test
    void unknownWalletThrowsNotFound() {
        UUID missing = UUID.randomUUID();
        assertThatThrownBy(() -> service.getWallet(missing))
                .isInstanceOf(WalletNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }

    @Test
    void depositAndWithdrawThroughService() {
        Wallet wallet = service.createWallet("Lebo", "0731112222");
        service.deposit(wallet.getId(), new BigDecimal("1000.00"));
        Wallet updated = service.withdraw(wallet.getId(), new BigDecimal("250.00"));
        assertThat(updated.getBalance()).isEqualByComparingTo("750.00");
    }

    @Test
    void listsAllWallets() {
        service.createWallet("A One", "0611111111");
        service.createWallet("B Two", "0622222222");
        assertThat(service.listWallets()).hasSize(2);
    }

    @Test
    void phoneNormalisation() {
        assertThat(WalletService.normalisePhone("0658648283")).isEqualTo("+27658648283");
        assertThat(WalletService.normalisePhone("+27658648283")).isEqualTo("+27658648283");
    }
}
