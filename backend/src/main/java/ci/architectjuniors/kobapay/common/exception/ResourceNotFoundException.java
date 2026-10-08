// Represents a requested resource that is absent from the persistent application state.
package ci.architectjuniors.kobapay.common.exception;

/** Provides a shared domain base for resource-specific HTTP 404 errors. */
public class ResourceNotFoundException extends RuntimeException {
    /** Creates a client-safe resource-not-found message. */
    public ResourceNotFoundException(String message) {
        // Preserves the specific resource message for RFC 9457 handling.
        super(message);
    }
}
