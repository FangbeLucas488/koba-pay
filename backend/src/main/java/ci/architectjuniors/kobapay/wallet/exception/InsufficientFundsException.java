// Represents a withdrawal that exceeds the locked wallet balance.
package ci.architectjuniors.kobapay.wallet.exception;

/** Signals that a wallet does not hold the requested withdrawal amount. */
public class InsufficientFundsException extends RuntimeException {
    /** Creates the stable message returned with HTTP 422. */
    public InsufficientFundsException() {
        // Explains rejection without changing or exposing wallet persistence state.
        super("The wallet balance is insufficient for this withdrawal.");
    }
}
