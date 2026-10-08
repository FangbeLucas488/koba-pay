// Verifies national phone normalization independently from persistence and HTTP.
package ci.architectjuniors.kobapay.user.service;

// Imports the domain error raised for unsupported numbers.
import ci.architectjuniors.kobapay.user.exception.InvalidPhoneNumberException;
// Provides the JUnit 5 test annotation.
import org.junit.jupiter.api.Test;
// Provides assertions for expected values and domain failures.
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Covers accepted C�te d'Ivoire mobile formats and invalid prefixes. */
class PhoneNumberNormalizerTest {
    // Exercises the same stateless canonicalizer used by user registration.
    private final PhoneNumberNormalizer normalizer = new PhoneNumberNormalizer();

    /** Canonicalizes a national number containing common display separators. */
    @Test
    void normalizesFormattedNationalNumber() {
        // Keeps all accepted forms in the persisted +225 ten-digit representation.
        assertEquals("+2250712345678", normalizer.normalize("07 12 34 56 78"));
    }

    /** Canonicalizes international dialling-prefix forms to the same phone value. */
    @Test
    void normalizesInternationalAndTrunkPrefixes() {
        // Accepts the plus-prefixed international form.
        assertEquals("+2250712345678", normalizer.normalize("+225 07 12 34 56 78"));
        // Accepts the international 00 access form.
        assertEquals("+2250712345678", normalizer.normalize("00225 07 12 34 56 78"));
        // Accepts an optional domestic trunk zero before the ten-digit national number.
        assertEquals("+2250712345678", normalizer.normalize("00712345678"));
    }

    /** Rejects unsupported prefixes and legacy lengths instead of guessing. */
    @Test
    void rejectsUnsupportedMobileFormats() {
        // Keeps a landline-like prefix out of the supported mobile domain.
        assertThrows(InvalidPhoneNumberException.class, () -> normalizer.normalize("0212345678"));
        // Requires the ten-digit national format and does not infer an operator.
        assertThrows(InvalidPhoneNumberException.class, () -> normalizer.normalize("07123456"));
    }
}
