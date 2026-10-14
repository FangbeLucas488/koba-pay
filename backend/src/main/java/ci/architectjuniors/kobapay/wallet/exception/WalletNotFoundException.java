package ci.architectjuniors.kobapay.wallet.exception;

import ci.architectjuniors.kobapay.common.exception.ResourceNotFoundException;

/** Erreur de domaine levée lorsqu’un portefeuille demandé est absent. */
public class WalletNotFoundException extends ResourceNotFoundException {
    public WalletNotFoundException() {
        super("Le portefeuille demandé est introuvable.");
    }
}
