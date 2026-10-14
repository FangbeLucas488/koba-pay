package ci.architectjuniors.kobapay.user.exception;

/** Signale que le numéro fourni ne correspond pas à un mobile ivoirien accepté. */
public class InvalidPhoneNumberException extends RuntimeException {
    public InvalidPhoneNumberException() {
        super("Le numéro doit correspondre à un téléphone mobile ivoirien valide.");
    }
}
