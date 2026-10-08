// Représente un numéro mobile canonique qui appartient déjà à un autre profil.
package ci.architectjuniors.kobapay.user.exception;

/** Signale qu’un numéro de téléphone ne peut pas être enregistré plus d’une fois. */
public class DuplicatePhoneNumberException extends RuntimeException {
    /** Crée le message de conflit stable renvoyé en HTTP 409. */
    public DuplicatePhoneNumberException() {
        // Donne aux clients une explication claire de doublon sans exposer de détails SQL.
        super("A user with this phone number already exists.");
    }
}
