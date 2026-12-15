package za.co.siba18k.zarremit.wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

/**
 * Business Logic layer (same role as ContactManager in your DSW03A1 C# project).
 *
 * The repository arrives through the constructor: this is Dependency Injection.
 * No "new InMemoryWalletRepository()" anywhere, so tests can pass in any implementation.
 */
@Service
public class WalletService {

    private final WalletRepository repository;

    public WalletService(WalletRepository repository) {
        this.repository = repository;
    }

    public Wallet createWallet(String ownerName, String phoneNumber) {
        String phone = normalisePhone(phoneNumber);
        if (repository.existsByPhoneNumber(phone)) {
            throw new DuplicateWalletException(phone);
        }
        return repository.save(new Wallet(ownerName.trim(), phone));
    }

    public Wallet getWallet(UUID id) {
        return repository.findById(id).orElseThrow(() -> new WalletNotFoundException(id));
    }

    public List<Wallet> listWallets() {
        return repository.findAll();
    }

    public Wallet deposit(UUID id, BigDecimal amount) {
        Wallet wallet = getWallet(id);
        wallet.deposit(amount);
        return repository.save(wallet);
    }

    public Wallet withdraw(UUID id, BigDecimal amount) {
        Wallet wallet = getWallet(id);
        wallet.withdraw(amount);
        return repository.save(wallet);
    }

    /** Stores every number in international format: 0821234567 becomes +27821234567. */
    static String normalisePhone(String phone) {
        String digits = phone.replaceAll("\\s", "");
        return digits.startsWith("0") ? "+27" + digits.substring(1) : digits;
    }
}
