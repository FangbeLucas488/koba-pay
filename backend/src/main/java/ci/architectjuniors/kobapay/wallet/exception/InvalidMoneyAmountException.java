package ci.architectjuniors.kobapay.wallet.exception;

/** Signale un montant nul, négatif ou fractionnaire pour un mouvement XOF. */
public class InvalidMoneyAmountException extends RuntimeException {
    public InvalidMoneyAmountException() {
        super("Le montant doit être un entier XOF strictement positif de 19 chiffres au maximum.");
    }
}
