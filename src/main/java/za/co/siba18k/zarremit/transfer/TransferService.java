package za.co.siba18k.zarremit.transfer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.siba18k.zarremit.fx.FxQuote;
import za.co.siba18k.zarremit.fx.FxQuoteService;
import za.co.siba18k.zarremit.wallet.Wallet;
import za.co.siba18k.zarremit.wallet.WalletNotFoundException;
import za.co.siba18k.zarremit.wallet.WalletRepository;

/**
 * Atomic, idempotent, deadlock-free money movement service.
 *
 * Key fintech patterns implemented here:
 *  1. Idempotency-Key deduplication: retrying the exact same transfer returns the original
 *     receipt with zero double-charging; reusing the key with different inputs fails with 409.
 *  2. Consistent lock ordering: wallet-to-wallet transfers ALWAYS acquire SELECT ... FOR UPDATE
 *     locks in ascending UUID order so concurrent A->B and B->A transfers can NEVER deadlock.
 *  3. Atomic @Transactional boundary: debit, credit, and ledger write succeed or roll back together.
 */
@Service
public class TransferService {

    private final WalletRepository walletRepository;
    private final TransferRepository transferRepository;
    private final FxQuoteService fxQuoteService;

    public TransferService(
            WalletRepository walletRepository,
            TransferRepository transferRepository,
            FxQuoteService fxQuoteService) {
        this.walletRepository = walletRepository;
        this.transferRepository = transferRepository;
        this.fxQuoteService = fxQuoteService;
    }

    @Transactional
    public TransferResult transferBetweenWallets(
            String idempotencyKey,
            UUID sourceWalletId,
            UUID destinationWalletId,
            BigDecimal rawAmount) {
        String key = requireKey(idempotencyKey);
        if (sourceWalletId.equals(destinationWalletId)) {
            throw new IllegalArgumentException("Source and destination wallets must be different");
        }
        BigDecimal amount = rawAmount.setScale(2, RoundingMode.HALF_EVEN);

        Optional<Transfer> existing = transferRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            Transfer prior = existing.get();
            boolean sameRequest = prior.getTransferType() == Transfer.TransferType.WALLET_TRANSFER
                    && prior.getSourceWalletId().equals(sourceWalletId)
                    && Objects.equals(prior.getDestinationWalletId(), destinationWalletId)
                    && prior.getSourceAmount().compareTo(amount) == 0;
            if (!sameRequest) {
                throw new IdempotencyConflictException(key);
            }
            return new TransferResult(prior, true);
        }

        // Deadlock prevention: always lock the smaller UUID first!
        boolean sourceFirst = sourceWalletId.compareTo(destinationWalletId) < 0;
        UUID firstId = sourceFirst ? sourceWalletId : destinationWalletId;
        UUID secondId = sourceFirst ? destinationWalletId : sourceWalletId;

        Wallet first = walletRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new WalletNotFoundException(firstId));
        Wallet second = walletRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new WalletNotFoundException(secondId));

        Wallet source = sourceFirst ? first : second;
        Wallet destination = sourceFirst ? second : first;

        source.withdraw(amount);
        destination.deposit(amount);

        walletRepository.save(source);
        walletRepository.save(destination);

        Transfer transfer = transferRepository.save(
                Transfer.walletTransfer(key, sourceWalletId, destinationWalletId, amount));
        return new TransferResult(transfer, false);
    }

    @Transactional
    public TransferResult sendRemittance(
            String idempotencyKey,
            UUID sourceWalletId,
            String targetCurrency,
            BigDecimal rawAmountZar,
            String recipientName,
            String recipientPhone) {
        String key = requireKey(idempotencyKey);
        FxQuote quote = fxQuoteService.quote(rawAmountZar, targetCurrency);
        String cleanRecipientName = recipientName.trim();
        String cleanRecipientPhone = recipientPhone.replaceAll("\\s", "");

        Optional<Transfer> existing = transferRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            Transfer prior = existing.get();
            boolean sameRequest = prior.getTransferType() == Transfer.TransferType.REMITTANCE
                    && prior.getSourceWalletId().equals(sourceWalletId)
                    && prior.getTargetCurrency().equals(quote.targetCurrency())
                    && prior.getSourceAmount().compareTo(quote.sourceAmountZar()) == 0
                    && Objects.equals(prior.getRecipientPhone(), cleanRecipientPhone);
            if (!sameRequest) {
                throw new IdempotencyConflictException(key);
            }
            return new TransferResult(prior, true);
        }

        Wallet source = walletRepository.findByIdForUpdate(sourceWalletId)
                .orElseThrow(() -> new WalletNotFoundException(sourceWalletId));

        // Debit principal + remittance fee atomically.
        source.withdraw(quote.totalDebitZar());
        walletRepository.save(source);

        Transfer transfer = transferRepository.save(Transfer.remittance(
                key,
                sourceWalletId,
                quote.targetCurrency(),
                quote.sourceAmountZar(),
                quote.feeZar(),
                quote.exchangeRate(),
                quote.targetAmount(),
                cleanRecipientName,
                cleanRecipientPhone));
        return new TransferResult(transfer, false);
    }

    @Transactional(readOnly = true)
    public Transfer getTransfer(UUID id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Transfer> listWalletTransfers(UUID walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }
        return transferRepository.findAllForWallet(walletId);
    }

    private static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }
        String trimmed = key.trim();
        if (trimmed.length() > 100) {
            throw new IllegalArgumentException("Idempotency-Key must be at most 100 characters");
        }
        return trimmed;
    }
}
