package ci.architectjuniors.kobapay.wallet.exception;

/** Indique qu’un dépôt dépasserait la précision prise en charge par le solde XOF. */
public class WalletBalanceLimitExceededException extends RuntimeException {

    public WalletBalanceLimitExceededException() {
        super("Le solde maximal du portefeuille serait dépassé.");
    }
}
