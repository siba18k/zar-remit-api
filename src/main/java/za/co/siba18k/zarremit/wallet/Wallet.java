package za.co.siba18k.zarremit.wallet;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Domain entity + JPA table mapping for a customer's ZAR wallet.
 *
 * Business rules (no negative deposits, no overdrafts) remain inside the entity.
 * {@code @Version} adds optimistic locking as a second safety net alongside our
 * database {@code SELECT ... FOR UPDATE} pessimistic row locks.
 */
@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "phone_number", nullable = false, unique = true)
    private String phoneNumber;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Required by JPA / Hibernate to instantiate rows read from SQL. */
    protected Wallet() {
    }

    public Wallet(String ownerName, String phoneNumber) {
        this.id = UUID.randomUUID();
        this.ownerName = Objects.requireNonNull(ownerName, "ownerName");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber");
        this.currency = "ZAR";
        this.createdAt = Instant.now();
        this.balance = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_EVEN);
    }

    public void deposit(BigDecimal amount) {
        requirePositive(amount);
        balance = balance.add(normalise(amount));
    }

    public void withdraw(BigDecimal amount) {
        requirePositive(amount);
        BigDecimal value = normalise(amount);
        if (balance.compareTo(value) < 0) {
            throw new InsufficientFundsException(id, balance, value);
        }
        balance = balance.subtract(value);
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }

    private static BigDecimal normalise(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_EVEN);
    }

    public UUID getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
    public BigDecimal getBalance() { return balance; }
    public long getVersion() { return version; }
}
