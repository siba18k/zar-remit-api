package za.co.siba18k.zarremit.transfer;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.siba18k.zarremit.transfer.dto.TransferDtos.RemittanceRequest;
import za.co.siba18k.zarremit.transfer.dto.TransferDtos.TransferResponse;
import za.co.siba18k.zarremit.transfer.dto.TransferDtos.WalletTransferRequest;

/**
 * REST API for wallet-to-wallet ZAR transfers and cross-border remittances.
 *
 * All write endpoints require an {@code Idempotency-Key} HTTP header:
 *  - First execution returns {@code 201 Created} + {@code Location} header.
 *  - Identical retry returns {@code 200 OK} + {@code Idempotent-Replayed: true} (zero double-charge).
 */
@RestController
@RequestMapping("/api/v1")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping("/transfers/wallet")
    public ResponseEntity<TransferResponse> transferBetweenWallets(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody WalletTransferRequest request) {
        TransferResult result = transferService.transferBetweenWallets(
                idempotencyKey,
                request.sourceWalletId(),
                request.destinationWalletId(),
                request.amount());
        return toResponse(result);
    }

    @PostMapping("/transfers/remittance")
    public ResponseEntity<TransferResponse> sendRemittance(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody RemittanceRequest request) {
        TransferResult result = transferService.sendRemittance(
                idempotencyKey,
                request.sourceWalletId(),
                request.targetCurrency(),
                request.amountZar(),
                request.recipientName(),
                request.recipientPhone());
        return toResponse(result);
    }

    @GetMapping("/transfers/{id}")
    public TransferResponse getTransfer(@PathVariable UUID id) {
        return TransferResponse.from(transferService.getTransfer(id));
    }

    @GetMapping("/wallets/{walletId}/transfers")
    public List<TransferResponse> listWalletTransfers(@PathVariable UUID walletId) {
        return transferService.listWalletTransfers(walletId)
                .stream()
                .map(TransferResponse::from)
                .toList();
    }

    private static ResponseEntity<TransferResponse> toResponse(TransferResult result) {
        TransferResponse body = TransferResponse.from(result.transfer());
        if (result.replayed()) {
            return ResponseEntity.ok()
                    .header("Idempotent-Replayed", "true")
                    .body(body);
        }
        return ResponseEntity
                .created(URI.create("/api/v1/transfers/" + body.id()))
                .header("Idempotent-Replayed", "false")
                .body(body);
    }
}
