package za.co.siba18k.zarremit.wallet;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain entity: a customer's ZAR wallet.
 *
 * C# comparison: this is like a class with private setters. Business rules
 * (no negative deposits, no overdrafts) live HERE, so no other layer can put
 * a wallet into an invalid state.
 *
 * Money is always BigDecimal (C# equivalent: decimal). Never use double for money:
 * 0.1 + 0.2 != 0.3 in floating point.
 */
public class Wallet {

    private final UUID id;
    private final String ownerName;
    private final String phoneNumber;
    private final String currency;
    private final Instant createdAt;
    private BigDecimal balance;

    public Wallet(String ownerName, String phoneNumber) {
        this.id = UUID.randomUUID();
        this.ownerName = Objects.requireNonNull(ownerName, "ownerName");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber");
        this.currency = "ZAR";
        this.createdAt = Instant.now();
        this.balance = BigDecimal.ZERO.setScale(2);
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
        return amount.setScale(2, RoundingMode.HALF_EVEN); // banker's rounding
    }

    public UUID getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getCurrency() { return currency; }
    public Instant getCreatedAt() { return createdAt; }
    public BigDecimal getBalance() { return balance; }
}
