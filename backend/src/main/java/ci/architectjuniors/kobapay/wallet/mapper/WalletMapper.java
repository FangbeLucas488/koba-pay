// Maps wallet persistence data to API response types at the wallet boundary.
package ci.architectjuniors.kobapay.wallet.mapper;

// Uses the focused balance representation.
import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
// Uses the public wallet representation.
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
// Maps the persistent wallet entity.
import ci.architectjuniors.kobapay.wallet.entity.Wallet;

/** Keeps wallet entity relationships outside the REST serialization layer. */
public class WalletMapper {
    /** Creates a stateless wallet mapper. */
    public WalletMapper() {
        // Requires no dependencies because wallet response fields are local.
    }

    /** Maps a wallet and its owner identifier to a transport DTO. */
    public WalletResponse toResponse(Wallet wallet) {
        // Copies only the wallet fields exposed by the API contract.
        return new WalletResponse(wallet.getId(), wallet.getUser().getId(), wallet.getBalance(), wallet.getCurrency(), wallet.getCreatedAt());
    }

    /** Maps the current balance without exposing wallet persistence fields. */
    public WalletBalanceResponse toBalance(Wallet wallet) {
        // Includes only the wallet id, exact balance, and explicit currency.
        return new WalletBalanceResponse(wallet.getId(), wallet.getBalance(), wallet.getCurrency());
    }
}
