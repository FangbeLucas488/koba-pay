package ci.architectjuniors.kobapay.common.exception;

/** Erreur de base pour signaler qu’une ressource demandée n’existe pas. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
