package ci.architectesjuniors.koba_pay.common.security;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import ci.architectesjuniors.koba_pay.user.entity.Role;

class JwtServiceTest {

    private static String secret(String seed4) {
        return Base64.getEncoder().encodeToString(seed4.repeat(8).getBytes(UTF_8)); // 32 octets
    }

    private static JwtService service(String seed, Duration ttl, String issuer) {
        return new JwtService(new JwtProperties(secret(seed), ttl, issuer));
    }

    @Test
    void generateThenParse_roundTrip() {
        JwtService jwt = service("aaaa", Duration.ofMinutes(30), "koba-pay");

        AuthUser user = jwt.parse(jwt.generate(42L, Role.ADMIN)).orElseThrow();

        assertThat(user).isEqualTo(new AuthUser(42L, Role.ADMIN));
        assertThat(jwt.expiresInSeconds()).isEqualTo(1800);
    }

    @Test
    void parse_expiredToken_isRejected() {
        JwtService jwt = service("aaaa", Duration.ofSeconds(-10), "koba-pay");

        assertThat(jwt.parse(jwt.generate(1L, Role.USER))).isEmpty();
    }

    @Test
    void parse_tokenSignedWithAnotherKey_isRejected() {
        String token = service("bbbb", Duration.ofMinutes(5), "koba-pay").generate(1L, Role.USER);

        assertThat(service("aaaa", Duration.ofMinutes(5), "koba-pay").parse(token)).isEmpty();
    }

    @Test
    void parse_wrongIssuer_isRejected() {
        String token = service("aaaa", Duration.ofMinutes(5), "autre").generate(1L, Role.USER);

        assertThat(service("aaaa", Duration.ofMinutes(5), "koba-pay").parse(token)).isEmpty();
    }

    @Test
    void parse_forgedPayload_isRejected() {
        JwtService jwt = service("aaaa", Duration.ofMinutes(5), "koba-pay");
        String[] parts = jwt.generate(1L, Role.USER).split("\\.");
        String forged = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"1\",\"role\":\"ADMIN\",\"iss\":\"koba-pay\"}".getBytes(UTF_8));

        assertThat(jwt.parse(parts[0] + "." + forged + "." + parts[2])).isEmpty();
    }

    @Test
    void parse_garbage_isRejected() {
        JwtService jwt = service("aaaa", Duration.ofMinutes(5), "koba-pay");

        assertThat(jwt.parse("not-a-jwt")).isEmpty();
        assertThat(jwt.parse("")).isEmpty();
    }

    @Test
    void constructor_shortSecret_failsFast() {
        String shortSecret = Base64.getEncoder().encodeToString("0123456789abcdef".getBytes(UTF_8)); // 16 octets

        assertThatThrownBy(() -> new JwtService(new JwtProperties(shortSecret, Duration.ofMinutes(5), "koba-pay")))
                .isInstanceOf(IllegalStateException.class);
    }
}