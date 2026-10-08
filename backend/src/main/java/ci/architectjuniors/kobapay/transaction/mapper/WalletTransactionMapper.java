// Converts immutable ledger entities into safe API response DTOs.
package ci.architectjuniors.kobapay.transaction.mapper;

// Uses the response contract exposed by transaction endpoints.
import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
// Maps a persisted successful ledger entity.
import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;

/** Keeps JSON serialization separate from persistence relationships. */
public class WalletTransactionMapper {
    /** Creates a stateless transaction mapper. */
    public WalletTransactionMapper() {
        // Requires no dependencies because response fields come from the entity.
    }

    /** Copies ledger values into a transport DTO without exposing JPA objects. */
    public WalletTransactionResponse toResponse(WalletTransaction transaction) {
        // Extracts the owning wallet id while the service transaction is active.
        return new WalletTransactionResponse(
                // Includes the generated ledger record identifier.
                transaction.getId(),
                // Includes the related wallet identifier only.
                transaction.getWallet().getId(),
                // Includes the immutable transaction type.
                transaction.getType(),
                // Includes the exact whole-XOF amount.
                transaction.getAmount(),
                // Includes the audit balance before the operation.
                transaction.getBalanceBefore(),
                // Includes the audit balance after the operation.
                transaction.getBalanceAfter(),
                // Includes the server-generated creation time.
                transaction.getCreatedAt(),
                // Includes the optional caller description.
                transaction.getDescription(),
                // Includes the unique public reference.
                transaction.getReference()
        );
    }
}
