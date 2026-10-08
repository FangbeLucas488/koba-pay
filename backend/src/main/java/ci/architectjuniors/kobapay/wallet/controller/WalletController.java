// Exposes wallet reads and simulated money operations over the versioned REST API.
package ci.architectjuniors.kobapay.wallet.controller;

// Uses exact money request values validated at the HTTP boundary.
import ci.architectjuniors.kobapay.wallet.dto.MoneyRequest;
// Uses wallet and balance response DTOs.
import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
// Delegates wallet operations to the application service.
import ci.architectjuniors.kobapay.wallet.service.WalletService;
// Uses the immutable transaction response DTO.
import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
// Validates transaction requests before service invocation.
import jakarta.validation.Valid;
// Provides ordered history results.
import java.util.List;
// Uses UUID route identifiers.
import java.util.UUID;
// Documents operations in OpenAPI.
import io.swagger.v3.oas.annotations.Operation;
// Groups routes by the wallet domain in Swagger UI.
import io.swagger.v3.oas.annotations.tags.Tag;
// Specifies HTTP status for newly created ledger resources.
import org.springframework.http.HttpStatus;
// Returns explicit HTTP statuses for transaction creation.
import org.springframework.http.ResponseEntity;
// Maps versioned REST routes.
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Provides balance, history, deposit, and withdrawal endpoints. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Wallets", description = "XOF wallet reads and simulated operations")
public class WalletController {
    // Coordinates locked balance changes and wallet reads.
    private final WalletService walletService;

    /** Receives the wallet application service through constructor injection. */
    public WalletController(WalletService walletService) {
        // Retains the wallet-domain entry point for all routes.
        this.walletService = walletService;
    }

    /** Retrieves the wallet owned by a user. */
    @GetMapping("/users/{userId}/wallet")
    @Operation(summary = "Get a user's wallet", description = "Returns the one wallet provisioned during registration.")
    public WalletResponse getByUser(@PathVariable UUID userId) {
        // Delegates ownership lookup and entity-to-DTO mapping to the service.
        return walletService.getByUserId(userId);
    }

    /** Retrieves wallet metadata and the current exact balance by wallet id. */
    @GetMapping("/wallets/{walletId}")
    @Operation(summary = "Get a wallet", description = "Returns wallet ownership, currency, and current balance.")
    public WalletResponse get(@PathVariable UUID walletId) {
        // Delegates wallet retrieval and missing-resource behavior to the service.
        return walletService.getById(walletId);
    }

    /** Retrieves a focused current-balance response for a wallet. */
    @GetMapping("/wallets/{walletId}/balance")
    @Operation(summary = "Get wallet balance", description = "Returns the current XOF balance without ledger details.")
    public WalletBalanceResponse getBalance(@PathVariable UUID walletId) {
        // Maps the persisted balance to a dedicated response DTO.
        return walletService.getBalance(walletId);
    }

    /** Creates a deposit ledger resource atomically and returns HTTP 201. */
    @PostMapping("/wallets/{walletId}/deposit")
    @Operation(summary = "Deposit XOF", description = "Credits a positive whole-XOF amount and records one transaction.")
    public ResponseEntity<WalletTransactionResponse> deposit(@PathVariable UUID walletId, @Valid @RequestBody MoneyRequest request) {
        // Delegates locking, balance update, and ledger creation to one service transaction.
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.deposit(walletId, request));
    }

    /** Creates a withdrawal ledger resource atomically or returns HTTP 422 for insufficient funds. */
    @PostMapping("/wallets/{walletId}/withdraw")
    @Operation(summary = "Withdraw XOF", description = "Debits available funds and records one successful transaction.")
    public ResponseEntity<WalletTransactionResponse> withdraw(@PathVariable UUID walletId, @Valid @RequestBody MoneyRequest request) {
        // Delegates overdraft checks and persistence atomicity to the wallet service.
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.withdraw(walletId, request));
    }

    /** Retrieves all successful operations for a wallet newest first. */
    @GetMapping("/wallets/{walletId}/transactions")
    @Operation(summary = "List wallet transactions", description = "Returns successful ledger records newest first.")
    public List<WalletTransactionResponse> history(@PathVariable UUID walletId) {
        // Returns immutable transaction DTOs without serializing JPA entities.
        return walletService.history(walletId);
    }
}
