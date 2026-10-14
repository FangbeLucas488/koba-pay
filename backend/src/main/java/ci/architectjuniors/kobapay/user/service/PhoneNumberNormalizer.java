package ci.architectjuniors.kobapay.user.service;

import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;

/** Canonicalise et valide les numéros mobiles ivoiriens avant leur persistance. */
public class PhoneNumberNormalizer {
    /** Accepte les formats nationaux et internationaux courants puis renvoie +225XXXXXXXXXX. */
    public String normalize(String input) {
        String compact = input == null ? "" : input.trim().replaceAll("[\\s().-]", "");
        if (compact.isEmpty()) {
            throw new InvalidPhoneNumberException();
        }
        String national = compact.startsWith("+225") ? compact.substring(4) : compact;
        if (national.startsWith("00225")) {
            national = national.substring(5);
        }
        if (national.startsWith("225") && national.length() == 13) {
            national = national.substring(3);
        }
        if (national.length() == 11 && national.startsWith("0")) {
            national = national.substring(1);
        }
        boolean validMobile = national.length() == 10
                && national.chars().allMatch(Character::isDigit)
                && (national.startsWith("01") || national.startsWith("05") || national.startsWith("07"));
        if (!validMobile) {
            throw new InvalidPhoneNumberException();
        }
        return "+225" + national;
    }
}
