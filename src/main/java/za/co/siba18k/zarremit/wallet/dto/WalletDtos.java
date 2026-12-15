package za.co.siba18k.zarremit.wallet.dto;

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

import za.co.siba18k.zarremit.wallet.Wallet;

/**
 * DTOs (Data Transfer Objects) are the JSON shapes the API accepts and returns.
 * Java "records" are immutable data classes (C#: public record CreateWalletRequest(...)).
 *
 * Keeping DTOs separate from the Wallet entity means clients can never set
 * fields like balance or id directly.
 */
public final class WalletDtos {

    private WalletDtos() { }

    public record CreateWalletRequest(
            @NotBlank @Size(min = 2, max = 80) String ownerName,
            @NotBlank
            @Pattern(regexp = "^(\\+27|0)[6-8][0-9]{8}$",
                     message = "must be a South African mobile number, e.g. 0821234567 or +27821234567")
            String phoneNumber) { }

    public record AmountRequest(
            @NotNull
            @DecimalMin(value = "0.01", message = "must be at least R0.01")
            @DecimalMax(value = "50000.00", message = "must not exceed R50,000 per transaction")
            @Digits(integer = 7, fraction = 2, message = "must have at most 2 decimal places")
            BigDecimal amount) { }

    public record WalletResponse(
            UUID id,
            String ownerName,
            String phoneNumber,
            String currency,
            BigDecimal balance,
            Instant createdAt) {

        public static WalletResponse from(Wallet w) {
            return new WalletResponse(w.getId(), w.getOwnerName(), w.getPhoneNumber(),
                    w.getCurrency(), w.getBalance(), w.getCreatedAt());
        }
    }
}
