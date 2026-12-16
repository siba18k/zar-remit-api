package za.co.siba18k.zarremit.wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business Logic layer for wallets.
 *
 * Notice what changed from Module 1 -> Module 2:
 *  - Zero SQL written here; WalletRepository swapped from in-memory to JPA/PostgreSQL.
 *  - {@code @Transactional} + {@code findByIdForUpdate} lock the wallet row during
 *    deposits and withdrawals, closing the Module 1 concurrency race condition.
 */
@Service
public class WalletService {

    private final WalletRepository repository;

    public WalletService(WalletRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Wallet createWallet(String ownerName, String phoneNumber) {
        String phone = normalisePhone(phoneNumber);
        if (repository.existsByPhoneNumber(phone)) {
            throw new DuplicateWalletException(phone);
        }
        return repository.save(new Wallet(ownerName.trim(), phone));
    }

    @Transactional(readOnly = true)
    public Wallet getWallet(UUID id) {
        return repository.findById(id).orElseThrow(() -> new WalletNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Wallet> listWallets() {
        return repository.findAll();
    }

    @Transactional
    public Wallet deposit(UUID id, BigDecimal amount) {
        Wallet wallet = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
        wallet.deposit(amount);
        return repository.save(wallet);
    }

    @Transactional
    public Wallet withdraw(UUID id, BigDecimal amount) {
        Wallet wallet = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
        wallet.withdraw(amount);
        return repository.save(wallet);
    }

    /** Stores every number in international format: 0821234567 becomes +27821234567. */
    static String normalisePhone(String phone) {
        String digits = phone.replaceAll("\\s", "");
        return digits.startsWith("0") ? "+27" + digits.substring(1) : digits;
    }
}
