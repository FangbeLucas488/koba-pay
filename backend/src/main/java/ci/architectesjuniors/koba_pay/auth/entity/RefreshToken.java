package ci.architectesjuniors.koba_pay.auth.entity;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un refresh token émis à un utilisateur.
 * On ne stocke JAMAIS la valeur brute, seulement son hash SHA-256 :
 * si la base fuite, les tokens volés sont inutilisables.
 */
@Entity
@Table(name = "refresh_tokens", indexes = @Index(name = "idx_refresh_family", columnList = "familyId"))
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Hash SHA-256 (hex) du token brut envoyé au client. */
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    private Long userId;

    /**
     * Identifiant de "session". Tous les tokens issus d'une même connexion
     * partagent
     * la même famille : on peut ainsi tout révoquer d'un coup en cas de vol.
     */
    @Column(nullable = false, length = 36)
    private String familyId;

    @Column(nullable = false)
    private Instant expiresAt;

    /** Vrai une fois le token consommé (rotation) ou révoqué (logout). */
    @Column(nullable = false)
    private boolean revoked;

    @Column(nullable = false)
    private Instant createdAt;
}