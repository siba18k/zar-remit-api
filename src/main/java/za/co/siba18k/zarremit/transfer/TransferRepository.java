package za.co.siba18k.zarremit.transfer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data JPA repository for the immutable transfer ledger. */
public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    /** Uses our composite indexes on source_wallet_id and destination_wallet_id. */
    @Query("""
            select t from Transfer t
            where t.sourceWalletId = :walletId or t.destinationWalletId = :walletId
            order by t.createdAt desc
            """)
    List<Transfer> findAllForWallet(@Param("walletId") UUID walletId);
}
