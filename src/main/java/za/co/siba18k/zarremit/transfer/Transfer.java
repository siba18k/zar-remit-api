package za.co.siba18k.zarremit.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Immutable ledger record of a completed wallet-to-wallet transfer or cross-border remittance.
 *
 * The {@code idempotencyKey} column is UNIQUE in SQL so network retries with the same
 * Idempotency-Key can never create a second charge.
 */
@Entity
@Table(name = "transfers")
public class Transfer {

    public enum TransferType {
        WALLET_TRANSFER,
        REMITTANCE
    }

    public enum TransferStatus {
        COMPLETED,
        FAILED
    }

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @Column(name = "source_wallet_id", nullable = false, updatable = false)
    private UUID sourceWalletId;

    @Column(name = "destination_wallet_id", updatable = false)
    private UUID destinationWalletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transfer_type", nullable = false, updatable = false)
    private TransferType transferType;

    @Column(name = "source_currency", nullable = false, updatable = false)
    private String sourceCurrency;

    @Column(name = "target_currency", nullable = false, updatable = false)
    private String targetCurrency;

    @Column(name = "source_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal sourceAmount;

    @Column(name = "fee_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal feeAmount;

    @Column(name = "exchange_rate", nullable = false, precision = 12, scale = 6, updatable = false)
    private BigDecimal exchangeRate;

    @Column(name = "target_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal targetAmount;

    @Column(name = "recipient_name", updatable = false)
    private String recipientName;

    @Column(name = "recipient_phone", updatable = false)
    private String recipientPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false)
    private TransferStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Transfer() {
    }

    private Transfer(
            String idempotencyKey,
            UUID sourceWalletId,
            UUID destinationWalletId,
            TransferType transferType,
            String targetCurrency,
            BigDecimal sourceAmount,
            BigDecimal feeAmount,
            BigDecimal exchangeRate,
            BigDecimal targetAmount,
            String recipientName,
            String recipientPhone) {
        this.id = UUID.randomUUID();
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.sourceWalletId = Objects.requireNonNull(sourceWalletId, "sourceWalletId");
        this.destinationWalletId = destinationWalletId;
        this.transferType = Objects.requireNonNull(transferType, "transferType");
        this.sourceCurrency = "ZAR";
        this.targetCurrency = Objects.requireNonNull(targetCurrency, "targetCurrency");
        this.sourceAmount = Objects.requireNonNull(sourceAmount, "sourceAmount");
        this.feeAmount = Objects.requireNonNull(feeAmount, "feeAmount");
        this.exchangeRate = Objects.requireNonNull(exchangeRate, "exchangeRate");
        this.targetAmount = Objects.requireNonNull(targetAmount, "targetAmount");
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.status = TransferStatus.COMPLETED;
        this.createdAt = Instant.now();
    }

    public static Transfer walletTransfer(
            String idempotencyKey,
            UUID sourceWalletId,
            UUID destinationWalletId,
            BigDecimal amount) {
        return new Transfer(
                idempotencyKey,
                sourceWalletId,
                Objects.requireNonNull(destinationWalletId, "destinationWalletId"),
                TransferType.WALLET_TRANSFER,
                "ZAR",
                amount,
                new BigDecimal("0.00"),
                new BigDecimal("1.000000"),
                amount,
                null,
                null);
    }

    public static Transfer remittance(
            String idempotencyKey,
            UUID sourceWalletId,
            String targetCurrency,
            BigDecimal sourceAmount,
            BigDecimal feeAmount,
            BigDecimal exchangeRate,
            BigDecimal targetAmount,
            String recipientName,
            String recipientPhone) {
        return new Transfer(
                idempotencyKey,
                sourceWalletId,
                null,
                TransferType.REMITTANCE,
                targetCurrency,
                sourceAmount,
                feeAmount,
                exchangeRate,
                targetAmount,
                recipientName,
                recipientPhone);
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public UUID getSourceWalletId() { return sourceWalletId; }
    public UUID getDestinationWalletId() { return destinationWalletId; }
    public TransferType getTransferType() { return transferType; }
    public String getSourceCurrency() { return sourceCurrency; }
    public String getTargetCurrency() { return targetCurrency; }
    public BigDecimal getSourceAmount() { return sourceAmount; }
    public BigDecimal getFeeAmount() { return feeAmount; }
    public BigDecimal getExchangeRate() { return exchangeRate; }
    public BigDecimal getTargetAmount() { return targetAmount; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public TransferStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
