// Defines the public JSON representation of a successful wallet operation.
package ci.architectjuniors.kobapay.transaction.dto;

// Exposes the operation kind from the transaction domain.
import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
// Uses exact decimal amounts in financial responses.
import java.math.BigDecimal;
// Communicates the operation timestamp.
import java.time.Instant;
// Identifies wallet and transaction resources with UUIDs.
import java.util.UUID;

/** Returns transaction details without exposing wallet or JPA objects. */
public record WalletTransactionResponse(
        // Identifies the immutable ledger record.
        UUID id,
        // Identifies the wallet that received this operation.
        UUID walletId,
        // Identifies whether the operation added or removed funds.
        WalletTransactionType type,
        // Returns the positive amount submitted by the client.
        BigDecimal amount,
        // Returns the recorded balance before the operation.
        BigDecimal balanceBefore,
        // Returns the recorded balance after the operation.
        BigDecimal balanceAfter,
        // Returns the server timestamp used for history ordering.
        Instant createdAt,
        // Returns caller context when supplied.
        String description,
        // Returns the unique reference generated for this operation.
        String reference
) {}
