package ci.architectjuniors.kobapay.user.exception;

/** Signale qu’un numéro de téléphone canonique est déjà associé à un profil. */
public class DuplicatePhoneNumberException extends RuntimeException {
    public DuplicatePhoneNumberException() {
        super("Un profil existe déjà avec ce numéro de téléphone.");
    }
}
