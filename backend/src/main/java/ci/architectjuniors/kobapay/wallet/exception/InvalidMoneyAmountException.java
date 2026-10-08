// Represents an invalid financial amount reaching the wallet application service.
package ci.architectjuniors.kobapay.wallet.exception;

/** Signals a non-positive or fractional XOF amount. */
public class InvalidMoneyAmountException extends RuntimeException {
    /** Creates the stable validation message returned as HTTP 400. */
    public InvalidMoneyAmountException() {
        // Explains that XOF transactions require positive whole-unit values.
        super("Amount must be a positive whole XOF amount.");
    }
}
