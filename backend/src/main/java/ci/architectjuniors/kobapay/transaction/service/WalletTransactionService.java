// Persists and maps successful immutable wallet operations.
package ci.architectjuniors.kobapay.transaction.service;

// Uses the public ledger response contract.
import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
// Constructs each ledger event with audit values.
import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;
// Supplies the operation type stored in each event.
import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
// Converts entities to transport DTOs.
import ci.architectjuniors.kobapay.transaction.mapper.WalletTransactionMapper;
// Persists successful operations and retrieves ordered history.
import ci.architectjuniors.kobapay.transaction.repository.WalletTransactionRepository;
// Uses wallet entities as transaction owners.
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
// Defines transaction boundaries and read-only query behavior.
import org.springframework.transaction.annotation.Transactional;
// Provides list results for history endpoints.
import java.util.List;
// Generates globally unique operation references.
import java.util.UUID;
// Registers this application service for dependency injection.
import org.springframework.stereotype.Service;

/** Persists one ledger row for each successful wallet mutation. */
@Service
public class WalletTransactionService {
    // Provides access to immutable transaction records.
    private final WalletTransactionRepository repository;
    // Converts entities to REST-safe response objects.
    private final WalletTransactionMapper mapper;

    /** Receives persistence access and the stateless DTO mapper. */
    public WalletTransactionService(WalletTransactionRepository repository, WalletTransactionMapper mapper) {
        // Retains the repository used for insert and history reads.
        this.repository = repository;
        // Retains the mapper used for stable API responses.
        this.mapper = mapper;
    }

    /** Creates exactly one ledger entry inside the caller's wallet transaction. */
    @Transactional
    public WalletTransactionResponse record(Wallet wallet, WalletTransactionType type, java.math.BigDecimal amount, java.math.BigDecimal balanceBefore, java.math.BigDecimal balanceAfter, String description) {
        // Normalizes optional caller text and represents blank input as JSON null.
        String normalizedDescription = description == null || description.isBlank() ? null : description.trim();
        // Builds a public reference with UUID entropy and a recognizable project prefix.
        String reference = "KP-" + UUID.randomUUID().toString().toUpperCase();
        // Creates the immutable event with the same values as the balance mutation.
        WalletTransaction transaction = new WalletTransaction(wallet, type, amount, balanceBefore, balanceAfter, normalizedDescription, reference);
        // Persists the operation in the same database transaction as the wallet update.
        WalletTransaction saved = repository.save(transaction);
        // Returns the DTO after the row has its identifier and server timestamp.
        return mapper.toResponse(saved);
    }

    /** Returns one wallet's ledger in stable newest-first order. */
    @Transactional(readOnly = true)
    public List<WalletTransactionResponse> history(UUID walletId) {
        // Maps ordered records to immutable API response objects.
        return repository.findByWallet_IdOrderByCreatedAtDescIdDesc(walletId).stream().map(mapper::toResponse).toList();
    }
}
