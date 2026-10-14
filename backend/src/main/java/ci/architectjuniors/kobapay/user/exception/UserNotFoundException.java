package ci.architectjuniors.kobapay.user.exception;

import ci.architectjuniors.kobapay.common.exception.ResourceNotFoundException;

/** Erreur de domaine levée lorsqu’un profil utilisateur est absent. */
public class UserNotFoundException extends ResourceNotFoundException {
    public UserNotFoundException() {
        super("Le profil utilisateur est introuvable.");
    }
}
