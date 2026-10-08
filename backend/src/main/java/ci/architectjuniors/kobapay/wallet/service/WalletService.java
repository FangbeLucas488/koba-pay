// Coordinates wallet reads and serialized deposit or withdrawal transactions.
package ci.architectjuniors.kobapay.wallet.service;

// Uses wallet and balance response DTOs.
import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
// Carries validated money amounts and optional descriptions.
import ci.architectjuniors.kobapay.wallet.dto.MoneyRequest;
// Maps wallet entities at the API boundary.
import ci.architectjuniors.kobapay.wallet.mapper.WalletMapper;
// Persists wallets and obtains pessimistic row locks.
import ci.architectjuniors.kobapay.wallet.repository.WalletRepository;
// Represents missing wallets.
import ci.architectjuniors.kobapay.wallet.exception.WalletNotFoundException;
// Represents rejected non-positive or fractional amounts.
import ci.architectjuniors.kobapay.wallet.exception.InvalidMoneyAmountException;
// Represents withdrawals that exceed available funds.
import ci.architectjuniors.kobapay.wallet.exception.InsufficientFundsException;
// Reads user entities when provisioning wallets at registration.
import ci.architectjuniors.kobapay.user.entity.User;
// Uses transaction response DTOs and operation types.
import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
// Persists the ledger entry in the balance transaction.
import ci.architectjuniors.kobapay.transaction.service.WalletTransactionService;
// Uses exact decimal arithmetic for financial operations.
import java.math.BigDecimal;
// Returns history as a sequence of response DTOs.
import java.util.List;
// Uses UUIDs for user and wallet route keys.
import java.util.UUID;
// Declares atomic database transaction boundaries.
import org.springframework.transaction.annotation.Transactional;
// Registers this application service with Spring.
import org.springframework.stereotype.Service;

/** Enforces one-wallet ownership and applies financially safe balance mutations. */
@Service
public class WalletService {
    // Persists wallet ownership, balances, and locked rows.
    private final WalletRepository walletRepository;
    // Converts wallet state into API DTOs.
    private final WalletMapper walletMapper;
    // Writes the corresponding successful ledger event.
    private final WalletTransactionService transactionService;

    /** Receives wallet persistence and ledger collaborators. */
    public WalletService(WalletRepository walletRepository, WalletMapper walletMapper, WalletTransactionService transactionService) {
        // Retains access to user wallets and mutation locks.
        this.walletRepository = walletRepository;
        // Retains response mapping logic.
        this.walletMapper = walletMapper;
        // Retains atomic ledger creation logic.
        this.transactionService = transactionService;
    }

    /** Creates the required initial zero-XOF wallet for a newly persisted user. */
    @Transactional
    public UUID createForUser(User user) {
        // Creates the only permitted wallet association with fixed XOF currency.
        var savedWallet = walletRepository.saveAndFlush(new ci.architectjuniors.kobapay.wallet.entity.Wallet(user));
        // Returns the generated identifier to the enclosing registration response.
        return savedWallet.getId();
    }

    /** Returns the single wallet owned by a user or a resource-not-found error. */
    @Transactional(readOnly = true)
    public WalletResponse getByUserId(UUID userId) {
        // Looks up the unique wallet foreign key and maps its public fields.
        return walletRepository.findByUser_Id(userId).map(walletMapper::toResponse).orElseThrow(WalletNotFoundException::new);
    }

    /** Returns one wallet by id without exposing persistence entities. */
    @Transactional(readOnly = true)
    public WalletResponse getById(UUID walletId) {
        // Resolves the resource or returns a consistent missing-wallet error.
        return walletRepository.findById(walletId).map(walletMapper::toResponse).orElseThrow(WalletNotFoundException::new);
    }

    /** Returns the exact current XOF balance for a wallet. */
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        // Loads the wallet and maps the focused balance representation.
        return walletRepository.findById(walletId).map(walletMapper::toBalance).orElseThrow(WalletNotFoundException::new);
    }

    /** Credits a positive whole-XOF amount and stores the matching ledger event atomically. */
    @Transactional
    public WalletTransactionResponse deposit(UUID walletId, MoneyRequest request) {
        // Delegates to the shared locked mutation path with the credit operation type.
        return mutate(walletId, request, WalletTransactionType.DEPOSIT);
    }

    /** Debits available funds and stores the matching ledger event atomically. */
    @Transactional
    public WalletTransactionResponse withdraw(UUID walletId, MoneyRequest request) {
        // Delegates to the shared locked mutation path with the debit operation type.
        return mutate(walletId, request, WalletTransactionType.WITHDRAWAL);
    }

    /** Returns ordered history only for an existing wallet resource. */
    @Transactional(readOnly = true)
    public List<WalletTransactionResponse> history(UUID walletId) {
        // Verifies wallet existence so an unknown id is distinct from an empty history.
        if (!walletRepository.existsById(walletId)) {
            // Uses the standard wallet-specific not-found response.
            throw new WalletNotFoundException();
        }
        // Returns all successful ledger events newest first.
        return transactionService.history(walletId);
    }

    /** Locks the wallet row, updates its balance, and writes one matching ledger record. */
    private WalletTransactionResponse mutate(UUID walletId, MoneyRequest request, WalletTransactionType type) {
        // Rejects missing bodies or unsupported money before any row can be changed.
        if (request == null || !isPositiveWholeXof(request.amount())) {
            // Keeps a defense-in-depth invariant in the service layer.
            throw new InvalidMoneyAmountException();
        }
        // Acquires the database write lock so concurrent operations serialize per wallet.
        var wallet = walletRepository.findByIdForUpdate(walletId).orElseThrow(WalletNotFoundException::new);
        // Retains the locked pre-operation value for balance checks and ledger audit.
        BigDecimal before = wallet.getBalance();
        // Uses decimal addition for credits and debit calculations.
        BigDecimal after;
        // Adds a deposit amount without any floating-point conversion.
        if (type == WalletTransactionType.DEPOSIT) {
            // Computes a whole-unit XOF result.
            after = before.add(request.amount());
        } else {
            // Rejects overdrafts before touching either balance or ledger.
            if (request.amount().compareTo(before) > 0) {
                // Leaves the managed entity and ledger untouched on insufficient funds.
                throw new InsufficientFundsException();
            }
            // Computes a non-negative balance after an accepted withdrawal.
            after = before.subtract(request.amount());
        }
        // Applies the computed value to the managed, pessimistically locked wallet row.
        wallet.setBalance(after);
        // Persists exactly one successful ledger event in the same transaction.
        return transactionService.record(wallet, type, request.amount(), before, after, request.description());
    }

    /** Accepts only non-null positive amounts with no non-zero fractional XOF digits. */
    private boolean isPositiveWholeXof(BigDecimal amount) {
        // Allows equivalent trailing zeroes while rejecting non-integer monetary values.
        return amount != null && amount.signum() > 0 && amount.stripTrailingZeros().scale() <= 0;
    }
}
