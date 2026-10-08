// Valide et canonicalise les formes saisies de numéros mobiles pris en charge en Côte d’Ivoire.
package ci.architectjuniors.kobapay.user.service;

// Utilise une erreur client dédiée lorsque l’entrée ne peut pas être normalisée en toute sécurité.
import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;

/** Produit la représentation canonique +225 plus dix chiffres requise par la persistance. */
public class PhoneNumberNormalizer {
    /** Normalise un numéro mobile formaté ou international de Côte d’Ivoire. */
    public String normalize(String input) {
        // Convertit null et les espaces autour en valeur qui échoue proprement plus bas.
        String compact = input == null ? "" : input.trim().replaceAll("[\\s().-]", "");
        // Refuse une valeur vide avant d’examiner tout préfixe international.
        if (compact.isEmpty()) {
            // Conserve les numéros téléphoniques mal formés dans la famille de validation HTTP 400.
            throw new InvalidPhoneNumberException();
        }
        // Supprime le préfixe international explicite lorsqu’il est présent.
        String national = compact.startsWith("+225") ? compact.substring(4) : compact;
        // Accepte le préfixe international 00 utilisé par certains appelants.
        if (national.startsWith("00225")) {
            // Supprime les chiffres d’accès international et le code pays.
            national = national.substring(5);
        }
        // Accepte un code pays sans le signe plus pour les saisies courantes.
        if (national.startsWith("225") && national.length() == 13) {
            // Supprime le code pays tout en conservant les dix chiffres nationaux.
            national = national.substring(3);
        }
        // Accepte un zéro de réseau optionnel avant le numéro mobile à dix chiffres.
        if (national.length() == 11 && national.startsWith("0")) {
            // Supprime uniquement le zéro de réseau ; aucun opérateur n’est déduit du préfixe.
            national = national.substring(1);
        }
        // Exige dix chiffres nationaux selon les familles de préfixes mobiles affectées.
        boolean validMobile = national.length() == 10
                && national.chars().allMatch(Character::isDigit)
                && (national.startsWith("01") || national.startsWith("05") || national.startsWith("07"));
        // Rejette les lignes fixes, longueurs mal formées et préfixes hors du plan de numérotation mobile.
        if (!validMobile) {
            // Ne devine pas un opérateur mobile à partir du préfixe validé.
            throw new InvalidPhoneNumberException();
        }
        // Stocke chaque numéro accepté dans une unique représentation canonique.
        return "+225" + national;
    }
}
