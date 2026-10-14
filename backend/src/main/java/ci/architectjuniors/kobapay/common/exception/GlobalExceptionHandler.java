package ci.architectjuniors.kobapay.common.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import ci.architectjuniors.kobapay.user.exception.DuplicatePhoneNumberException;
import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;
import ci.architectjuniors.kobapay.common.exception.ResourceNotFoundException;
import ci.architectjuniors.kobapay.wallet.exception.InsufficientFundsException;
import ci.architectjuniors.kobapay.wallet.exception.InvalidMoneyAmountException;
import ci.architectjuniors.kobapay.wallet.exception.WalletBalanceLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs de validation et de domaine en réponses HTTP Problem Details cohérentes. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Un ou plusieurs champs de la requête sont invalides.");
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage() == null ? "Valeur invalide." : error.getDefaultMessage())
        );
        problem.setProperty("errors", fieldErrors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Le corps de la requête est mal formé ou illisible.");
    }

    @ExceptionHandler(InvalidPhoneNumberException.class)
    public ProblemDetail handleInvalidPhone(InvalidPhoneNumberException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(InvalidMoneyAmountException.class)
    public ProblemDetail handleInvalidAmount(InvalidMoneyAmountException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(DuplicatePhoneNumberException.class)
    public ProblemDetail handleDuplicatePhone(DuplicatePhoneNumberException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrityConflict(DataIntegrityViolationException exception) {
        String constraint = constraintName(exception);
        if ("uk_users_phone_number".equalsIgnoreCase(constraint) || "users_phone_number_key".equalsIgnoreCase(constraint)) {
            return problem(HttpStatus.CONFLICT, "Un profil existe déjà avec ce numéro de téléphone.");
        }
        LOGGER.warn("Database constraint rejected an API request; constraint={}", constraint);
        return problem(HttpStatus.CONFLICT, "La requête entre en conflit avec une ressource existante.");
    }

    /** Recherche le nom SQL de la contrainte pour distinguer un doublon connu. */
    private String constraintName(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                return violation.getConstraintName();
            }
            cause = cause.getCause();
        }
        return null;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail handleInsufficientFunds(InsufficientFundsException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
    }

    @ExceptionHandler(WalletBalanceLimitExceededException.class)
    public ProblemDetail handleBalanceLimit(WalletBalanceLimitExceededException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        LOGGER.error("Unexpected error while handling an API request.", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur inattendue s’est produite.");
    }

    /** Construit la structure standardisée partagée par les gestionnaires d’erreur. */
    private ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(switch (status) {
            case BAD_REQUEST -> "Requête invalide";
            case CONFLICT -> "Conflit de ressource";
            case NOT_FOUND -> "Ressource introuvable";
            case UNPROCESSABLE_CONTENT -> "Opération impossible";
            case INTERNAL_SERVER_ERROR -> "Erreur interne";
            default -> status.name();
        });
        return problem;
    }
}
