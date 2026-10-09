package ci.architectesjuniors.koba_pay.common.validation;

public final class Patterns {
    /**
     * Mobile ivoirien : 10 chiffres (01/05/07), préfixe +225 ou 00225 optionnel.
     */
    public static final String PHONE_CI = "^(\\+225|00225)?(01|05|07)\\d{8}$";
    /** Lettres (accents inclus), espace, apostrophe, tiret : bloque HTML/script. */
    public static final String PERSON_NAME = "^\\p{L}[\\p{L} '\\-]*$";
    /**
     * 8-64 caractères ASCII imprimables, au moins une lettre et un chiffre (limite
     * BCrypt : 72 octets).
     */
    public static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d)[\\x20-\\x7E]{8,64}$";

    private Patterns() {
    }
}