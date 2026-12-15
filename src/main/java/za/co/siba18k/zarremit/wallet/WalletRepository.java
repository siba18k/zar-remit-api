package za.co.siba18k.zarremit.wallet;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data Access layer contract (C# equivalent: an IWalletRepository interface).
 *
 * The service depends on this INTERFACE, not on a concrete class. In Module 2
 * we replace the in-memory version with PostgreSQL without touching the service.
 */
public interface WalletRepository {

    Wallet save(Wallet wallet);

    Optional<Wallet> findById(UUID id);

    boolean existsByPhoneNumber(String phoneNumber);

    List<Wallet> findAll();
}
