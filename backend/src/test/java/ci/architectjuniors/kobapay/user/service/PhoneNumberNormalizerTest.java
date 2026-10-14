package ci.architectjuniors.kobapay.user.service;

import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Couvre les formats de numéros mobiles ivoiriens acceptés et rejetés. */
class PhoneNumberNormalizerTest {
    private final PhoneNumberNormalizer normalizer = new PhoneNumberNormalizer();

    @Test
    void normalizesFormattedNationalNumber() {
        assertEquals("+2250712345678", normalizer.normalize("07 12 34 56 78"));
    }

    @Test
    void normalizesInternationalAndTrunkPrefixes() {
        assertEquals("+2250712345678", normalizer.normalize("+225 07 12 34 56 78"));
        assertEquals("+2250712345678", normalizer.normalize("00225 07 12 34 56 78"));
        assertEquals("+2250712345678", normalizer.normalize("00712345678"));
    }

    @Test
    void rejectsUnsupportedMobileFormats() {
        assertThrows(InvalidPhoneNumberException.class, () -> normalizer.normalize("0212345678"));
        assertThrows(InvalidPhoneNumberException.class, () -> normalizer.normalize("07123456"));
    }
}
