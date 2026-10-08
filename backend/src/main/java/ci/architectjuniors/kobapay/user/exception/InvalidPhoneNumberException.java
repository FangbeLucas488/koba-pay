// Représente un numéro fourni par l’utilisateur hors des formats mobiles pris en charge en Côte d’Ivoire.
package ci.architectjuniors.kobapay.user.exception;

/** Signale qu’un numéro de téléphone ne peut pas être normalisé en un numéro mobile +225 pris en charge. */
public class InvalidPhoneNumberException extends RuntimeException {
    /** Crée le message de validation métier stable renvoyé en HTTP 400. */
    public InvalidPhoneNumberException() {
        // Conserve les règles de parsing détaillées internes tout en expliquant le format requis.
        super("Phone number must be a valid Cote d'Ivoire mobile number.");
    }
}
