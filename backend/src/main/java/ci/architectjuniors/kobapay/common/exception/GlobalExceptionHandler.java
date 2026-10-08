// Maps API failures to consistent RFC 9457 Problem Details without exposing internals.
package ci.architectjuniors.kobapay.common.exception;

// Represents database constraint conflicts at the persistence boundary.
import org.springframework.dao.DataIntegrityViolationException;
// Extracts the violated database constraint without logging submitted values.
import org.hibernate.exception.ConstraintViolationException;
// Preserves field-specific validation feedback.
import java.util.LinkedHashMap;
// Carries field error details in the standard error response.
import java.util.Map;
// Provides HTTP status values for RFC 9457 responses.
import org.springframework.http.HttpStatus;
// Creates standards-based error response documents.
import org.springframework.http.ProblemDetail;
// Identifies malformed JSON request bodies.
import org.springframework.http.converter.HttpMessageNotReadableException;
// Identifies validation failures from @Valid request bodies.
import org.springframework.web.bind.MethodArgumentNotValidException;
// Handles user registration conflicts.
import ci.architectjuniors.kobapay.user.exception.DuplicatePhoneNumberException;
// Handles invalid Cote d'Ivoire mobile numbers.
import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;
// Handles missing user and wallet resources.
import ci.architectjuniors.kobapay.common.exception.ResourceNotFoundException;
// Handles insufficient wallet funds.
import ci.architectjuniors.kobapay.wallet.exception.InsufficientFundsException;
// Handles invalid whole-XOF amounts reaching the service.
import ci.architectjuniors.kobapay.wallet.exception.InvalidMoneyAmountException;
// Writes unexpected server failures to the application log.
import org.slf4j.Logger;
// Provides the standard application logger factory.
import org.slf4j.LoggerFactory;
// Registers exception mappings across REST controllers.
import org.springframework.web.bind.annotation.ExceptionHandler;
// Applies error mappings globally to REST controllers.
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Returns stable RFC 9457 error bodies for validation and domain failures. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    // Retains unexpected exception details in server logs without returning them to clients.
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Returns HTTP 400 with field-level request validation feedback. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        // Creates a stable client error body without server implementation details.
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "One or more request fields are invalid.");
        // Preserves input field order and the first useful message for each field.
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        // Copies only safe field names and validation messages into the response.
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage())
        );
        // Exposes field feedback as an RFC 9457 extension property.
        problem.setProperty("errors", fieldErrors);
        // Returns the completed RFC 9457 document.
        return problem;
    }

    /** Returns HTTP 400 when the incoming JSON body cannot be parsed. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableRequest(HttpMessageNotReadableException exception) {
        // Hides parser internals while describing the malformed request.
        return problem(HttpStatus.BAD_REQUEST, "The request body is malformed or cannot be read.");
    }

    /** Returns HTTP 400 for unsupported or malformed mobile numbers. */
    @ExceptionHandler(InvalidPhoneNumberException.class)
    public ProblemDetail handleInvalidPhone(InvalidPhoneNumberException exception) {
        // Uses the domain's client-safe validation message.
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /** Returns HTTP 400 when an invalid amount reaches the service boundary. */
    @ExceptionHandler(InvalidMoneyAmountException.class)
    public ProblemDetail handleInvalidAmount(InvalidMoneyAmountException exception) {
        // Uses the domain's client-safe validation message.
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /** Returns HTTP 409 when a canonical phone number already exists. */
    @ExceptionHandler(DuplicatePhoneNumberException.class)
    public ProblemDetail handleDuplicatePhone(DuplicatePhoneNumberException exception) {
        // Returns the same status for pre-check conflicts and concurrent duplicates.
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    /** Returns HTTP 409 for database uniqueness conflicts that race the service pre-check. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrityConflict(DataIntegrityViolationException exception) {
        // Identifies the database rule so the client can receive a useful phone-specific conflict.
        String constraint = constraintName(exception);
        // Handles phone uniqueness races even when the earlier existence query saw no row.
        if ("uk_users_phone_number".equalsIgnoreCase(constraint) || "users_phone_number_key".equalsIgnoreCase(constraint)) {
            // Returns the same useful response as the normal service-level duplicate check.
            return problem(HttpStatus.CONFLICT, "A user with this phone number already exists.");
        }
        // Records only the constraint name, avoiding phone, email, and SQL value leakage.
        LOGGER.warn("Database constraint rejected an API request; constraint={}", constraint);
        // Avoids returning SQL, table, or constraint details to API clients.
        return problem(HttpStatus.CONFLICT, "The request conflicts with an existing resource.");
    }

    /** Finds a Hibernate constraint name in the persistence exception chain. */
    private String constraintName(DataIntegrityViolationException exception) {
        // Starts with the Spring data-access exception raised by repository persistence.
        Throwable cause = exception;
        // Searches nested persistence causes without reading SQL error values.
        while (cause != null) {
            // Returns the database constraint identifier when Hibernate exposes one.
            if (cause instanceof ConstraintViolationException violation) {
                // Names only the schema rule for safe server-side diagnostics.
                return violation.getConstraintName();
            }
            // Continues through nested driver and ORM exception wrappers.
            cause = cause.getCause();
        }
        // Signals that the driver did not expose a structured constraint name.
        return null;
    }

    /** Returns HTTP 404 for unknown users and wallets. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        // Preserves the domain's client-safe resource message.
        return problem(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** Returns HTTP 422 when a withdrawal exceeds the wallet's locked balance. */
    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail handleInsufficientFunds(InsufficientFundsException exception) {
        // Communicates a valid but currently impossible financial operation.
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
    }

    /** Logs unexpected failures and returns a stable HTTP 500 problem body. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        // Keeps server diagnostics while withholding stack traces and SQL details from callers.
        LOGGER.error("Unexpected error while handling an API request.", exception);
        // Returns a generic error detail with no internal exception message.
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    /** Builds a standard problem document with matching status, title, and detail. */
    private ProblemDetail problem(HttpStatus status, String detail) {
        // Couples the HTTP status and human-readable explanation in Spring's standard type.
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        // Gives clients a concise summary that corresponds to the selected status.
        problem.setTitle(status.getReasonPhrase());
        // Returns the RFC 9457 document for framework serialization.
        return problem;
    }
}
