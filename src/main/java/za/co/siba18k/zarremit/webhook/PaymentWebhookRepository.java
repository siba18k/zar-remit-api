package za.co.siba18k.zarremit.webhook;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository for payment webhook audit records. */
public interface PaymentWebhookRepository extends JpaRepository<PaymentWebhook, UUID> {

    Optional<PaymentWebhook> findByEventId(String eventId);

    List<PaymentWebhook> findByWalletIdOrderByReceivedAtDesc(UUID walletId);
}
