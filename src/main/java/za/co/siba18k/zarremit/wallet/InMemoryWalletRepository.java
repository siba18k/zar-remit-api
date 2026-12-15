package za.co.siba18k.zarremit.wallet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

/**
 * Module 1 storage: a thread-safe map in memory (data is lost on restart).
 *
 * {@code @Repository} tells Spring to create one instance of this class and
 * inject it wherever a WalletRepository is needed (C#: services.AddSingleton).
 */
@Repository
public class InMemoryWalletRepository implements WalletRepository {

    private final Map<UUID, Wallet> store = new ConcurrentHashMap<>();

    @Override
    public Wallet save(Wallet wallet) {
        store.put(wallet.getId(), wallet);
        return wallet;
    }

    @Override
    public Optional<Wallet> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public boolean existsByPhoneNumber(String phoneNumber) {
        return store.values().stream().anyMatch(w -> w.getPhoneNumber().equals(phoneNumber));
    }

    @Override
    public List<Wallet> findAll() {
        return new ArrayList<>(store.values());
    }
}
