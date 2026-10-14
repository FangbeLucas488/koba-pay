package ci.architectjuniors.kobapay.wallet.exception;

/** Signale qu’un retrait dépasse le solde disponible du portefeuille. */
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException() {
        super("Le solde du portefeuille est insuffisant pour ce retrait.");
    }
}
