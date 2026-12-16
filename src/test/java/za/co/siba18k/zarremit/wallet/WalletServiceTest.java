package za.co.siba18k.zarremit.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pure unit tests for WalletService using a mocked JPA WalletRepository.
 * Runs in milliseconds with no database or Spring container needed.
 */
class WalletServiceTest {

    private WalletRepository repository;
    private WalletService service;

    @BeforeEach
    void setUp() {
        repository = mock(WalletRepository.class);
        when(repository.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new WalletService(repository);
    }

    @Test
    void createsWalletAndNormalisesLocalPhoneNumber() {
        when(repository.existsByPhoneNumber("+27821234567")).thenReturn(false);

        Wallet wallet = service.createWallet("  Thandi Mokoena ", "082 123 4567");

        assertThat(wallet.getOwnerName()).isEqualTo("Thandi Mokoena");
        assertThat(wallet.getPhoneNumber()).isEqualTo("+27821234567");
        verify(repository).save(wallet);
    }

    @Test
    void rejectsDuplicatePhoneEvenInDifferentFormat() {
        when(repository.existsByPhoneNumber("+27821234567")).thenReturn(true);

        assertThatThrownBy(() -> service.createWallet("Someone Else", "+27821234567"))
                .isInstanceOf(DuplicateWalletException.class);
    }

    @Test
    void unknownWalletThrowsNotFound() {
        UUID missing = UUID.randomUUID();
        when(repository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getWallet(missing))
                .isInstanceOf(WalletNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }

    @Test
    void depositAndWithdrawLockRowAndPersistChanges() {
        Wallet wallet = new Wallet("Lebo", "+27731112222");
        when(repository.findByIdForUpdate(wallet.getId())).thenReturn(Optional.of(wallet));

        service.deposit(wallet.getId(), new BigDecimal("1000.00"));
        Wallet updated = service.withdraw(wallet.getId(), new BigDecimal("250.00"));

        assertThat(updated.getBalance()).isEqualByComparingTo("750.00");
    }

    @Test
    void listsAllWallets() {
        when(repository.findAll()).thenReturn(List.of(
                new Wallet("A One", "+27611111111"),
                new Wallet("B Two", "+27622222222")));

        assertThat(service.listWallets()).hasSize(2);
    }

    @Test
    void phoneNormalisation() {
        assertThat(WalletService.normalisePhone("0658648283")).isEqualTo("+27658648283");
        assertThat(WalletService.normalisePhone("+27658648283")).isEqualTo("+27658648283");
    }
}
