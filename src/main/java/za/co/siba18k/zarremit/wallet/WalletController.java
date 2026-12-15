package za.co.siba18k.zarremit.wallet;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.siba18k.zarremit.wallet.dto.WalletDtos.AmountRequest;
import za.co.siba18k.zarremit.wallet.dto.WalletDtos.CreateWalletRequest;
import za.co.siba18k.zarremit.wallet.dto.WalletDtos.WalletResponse;

/**
 * Presentation layer: turns HTTP requests into service calls and back into JSON.
 * No business rules here (same principle as your WinForms ContactsView).
 *
 * C# comparison: [ApiController] + [Route("api/v1/wallets")] in ASP.NET Core.
 */
@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService service;

    public WalletController(WalletService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<WalletResponse> create(@Valid @RequestBody CreateWalletRequest request) {
        Wallet wallet = service.createWallet(request.ownerName(), request.phoneNumber());
        return ResponseEntity
                .created(URI.create("/api/v1/wallets/" + wallet.getId()))   // 201 + Location header
                .body(WalletResponse.from(wallet));
    }

    @GetMapping
    public List<WalletResponse> list() {
        return service.listWallets().stream().map(WalletResponse::from).toList();
    }

    @GetMapping("/{id}")
    public WalletResponse get(@PathVariable UUID id) {
        return WalletResponse.from(service.getWallet(id));
    }

    @PostMapping("/{id}/deposits")
    public WalletResponse deposit(@PathVariable UUID id, @Valid @RequestBody AmountRequest request) {
        return WalletResponse.from(service.deposit(id, request.amount()));
    }

    @PostMapping("/{id}/withdrawals")
    public WalletResponse withdraw(@PathVariable UUID id, @Valid @RequestBody AmountRequest request) {
        return WalletResponse.from(service.withdraw(id, request.amount()));
    }
}
