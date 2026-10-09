package ci.architectesjuniors.koba_pay.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.auth.entity.RefreshToken;
import ci.architectesjuniors.koba_pay.auth.repository.RefreshTokenRepository;
import ci.architectesjuniors.koba_pay.common.exception.InvalidRefreshTokenException;
import lombok.RequiredArgsConstructor;

/**
 * Gère le cycle de vie des refresh tokens :
 * émission (login) -> rotation (refresh) -> révocation (logout).
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    /**
     * Générateur aléatoire cryptographiquement sûr (jamais java.util.Random pour un
     * secret !).
     */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final RefreshTokenProperties props;

    /**
     * Résultat d'une rotation : à qui appartient le token + le nouveau token brut à
     * renvoyer.
     */
    public record Rotation(Long userId, String newRawToken) {
    }

    /**
     * Appelé au login/register : démarre une NOUVELLE session (nouvelle famille).
     */
    @Transactional
    public String issue(Long userId) {
        return create(userId, UUID.randomUUID().toString());
    }

    /**
     * Échange un refresh token valide contre un nouveau (rotation).
     *
     * noRollbackFor est CRUCIAL : en cas de réutilisation détectée on révoque la
     * famille
     * PUIS on lance une exception. Sans cette option, Spring annulerait la
     * révocation
     * (rollback) et l'attaquant garderait l'accès.
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotation rotate(String rawToken) {
        RefreshToken current = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        // Token déjà consommé : soit un bug client, soit un vol. Par prudence on coupe
        // la session entière.
        if (current.isRevoked()) {
            repository.revokeFamily(current.getFamilyId());
            throw new InvalidRefreshTokenException();
        }
        if (current.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidRefreshTokenException();
        }

        // Usage unique : l'ancien token ne marchera plus jamais.
        current.setRevoked(true);
        String next = create(current.getUserId(), current.getFamilyId());
        return new Rotation(current.getUserId(), next);
    }

    /**
     * Logout : révoque toute la session. Silencieux si le token est inconnu
     * (idempotent).
     */
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId()));
    }

    private String create(Long userId, String familyId) {
        // 32 octets aléatoires = 256 bits, impossible à deviner. Encodé en Base64URL
        // pour voyager en JSON/HTTP.
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken entity = new RefreshToken();
        entity.setTokenHash(hash(raw)); // on stocke le hash, pas la valeur brute
        entity.setUserId(userId);
        entity.setFamilyId(familyId);
        entity.setCreatedAt(Instant.now());
        entity.setExpiresAt(Instant.now().plus(props.expiration()));
        entity.setRevoked(false);
        repository.save(entity);
        return raw; // la seule fois où la valeur brute existe : on la renvoie au client
    }

    /** SHA-256 en hexadécimal. Visible du package pour les tests. */
    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e); // ne peut pas arriver sur une JVM standard
        }
    }
}