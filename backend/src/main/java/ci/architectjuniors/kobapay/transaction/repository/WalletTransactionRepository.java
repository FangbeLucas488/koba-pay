// Encapsulates wallet history queries used by the transaction application service.
package ci.architectjuniors.kobapay.transaction.repository;

// Imports successful ledger records from the transaction module.
import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;
// Uses a list for ordered wallet history results.
import java.util.List;
// Carries wallet UUID identifiers in query methods.
import java.util.UUID;
// Provides standard CRUD persistence operations.
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads immutable ledger records newest first for each wallet. */
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, UUID> {
    /** Returns history newest first with a UUID tie-breaker for stable ordering. */
    List<WalletTransaction> findByWallet_IdOrderByCreatedAtDescIdDesc(UUID walletId);
}
