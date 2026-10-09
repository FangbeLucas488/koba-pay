package ci.architectesjuniors.koba_pay.common.exception;

public class TooManyAttemptsException extends RuntimeException {
    public TooManyAttemptsException() {
        super("Trop de tentatives. Réessayez dans 15 minutes.");
    }
}
