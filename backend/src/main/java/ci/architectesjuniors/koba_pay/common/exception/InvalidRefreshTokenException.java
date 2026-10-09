package ci.architectesjuniors.koba_pay.common.exception;

/**
 * Refresh token inconnu, expiré ou déjà utilisé -> 401.
 * Hérite de InvalidCredentialsException pour réutiliser son handler existant.
 */
public class InvalidRefreshTokenException extends InvalidCredentialsException {
    public InvalidRefreshTokenException() {
        super();
    }
}