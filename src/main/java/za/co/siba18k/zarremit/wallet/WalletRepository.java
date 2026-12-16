package za.co.siba18k.zarremit.wallet;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository: Spring generates the SQL implementation at startup.
 *
 * {@link #findByIdForUpdate(UUID)} emits {@code SELECT ... FROM wallets WHERE id = ? FOR UPDATE},
 * locking that wallet row until the surrounding {@code @Transactional} method commits so two
 * concurrent withdrawals cannot both pass the balance check.
 */
public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    boolean existsByPhoneNumber(String phoneNumber);

    Optional<Wallet> findByPhoneNumber(String phoneNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id = :id")
    Optional<Wallet> findByIdForUpdate(@Param("id") UUID id);
}
