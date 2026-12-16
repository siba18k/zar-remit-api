package za.co.siba18k.zarremit.transfer.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import za.co.siba18k.zarremit.transfer.Transfer;

/** Request and response DTOs for wallet transfers and cross-border remittances. */
public final class TransferDtos {

    private TransferDtos() { }

    public record WalletTransferRequest(
            @NotNull UUID sourceWalletId,
            @NotNull UUID destinationWalletId,
            @NotNull
            @DecimalMin(value = "0.01", message = "must be at least R0.01")
            @DecimalMax(value = "50000.00", message = "must not exceed R50,000 per transfer")
            @Digits(integer = 7, fraction = 2, message = "must have at most 2 decimal places")
            BigDecimal amount) { }

    public record RemittanceRequest(
            @NotNull UUID sourceWalletId,
            @NotBlank @Size(min = 3, max = 3) String targetCurrency,
            @NotNull
            @DecimalMin(value = "10.00", message = "minimum remittance is R10.00")
            @DecimalMax(value = "50000.00", message = "must not exceed R50,000 per remittance")
            @Digits(integer = 7, fraction = 2, message = "must have at most 2 decimal places")
            BigDecimal amountZar,
            @NotBlank @Size(min = 2, max = 80) String recipientName,
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$",
                     message = "must be an international E.164 phone number, e.g. +263771234567")
            String recipientPhone) { }

    public record TransferResponse(
            UUID id,
            String idempotencyKey,
            UUID sourceWalletId,
            UUID destinationWalletId,
            String transferType,
            String sourceCurrency,
            String targetCurrency,
            BigDecimal sourceAmount,
            BigDecimal feeAmount,
            BigDecimal totalDebitZar,
            BigDecimal exchangeRate,
            BigDecimal targetAmount,
            String recipientName,
            String recipientPhone,
            String status,
            Instant createdAt) {

        public static TransferResponse from(Transfer t) {
            return new TransferResponse(
                    t.getId(),
                    t.getIdempotencyKey(),
                    t.getSourceWalletId(),
                    t.getDestinationWalletId(),
                    t.getTransferType().name(),
                    t.getSourceCurrency(),
                    t.getTargetCurrency(),
                    t.getSourceAmount(),
                    t.getFeeAmount(),
                    t.getSourceAmount().add(t.getFeeAmount()),
                    t.getExchangeRate(),
                    t.getTargetAmount(),
                    t.getRecipientName(),
                    t.getRecipientPhone(),
                    t.getStatus().name(),
                    t.getCreatedAt());
        }
    }
}
