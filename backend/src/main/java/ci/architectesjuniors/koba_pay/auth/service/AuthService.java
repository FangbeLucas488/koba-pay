package ci.architectesjuniors.koba_pay.auth.service;

import ci.architectesjuniors.koba_pay.auth.dto.AuthResponse;
import ci.architectesjuniors.koba_pay.auth.dto.LoginRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RefreshRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RegisterRequest;

public interface AuthService {

    /**
     * Crée le compte (rôle USER) et son portefeuille (0 XOF), puis connecte
     * l'utilisateur (accessToken + refreshToken).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException
     *                                                                                    téléphone
     *                                                                                    ou
     *                                                                                    email
     *                                                                                    déjà
     *                                                                                    utilisé
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authentifie par téléphone ou email (accessToken + refreshToken).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.InvalidCredentialsException
     *                                                                                     identifiants
     *                                                                                     invalides
     *                                                                                     (message
     *                                                                                     volontairement
     *                                                                                     générique)
     * @throws ci.architectesjuniors.koba_pay.common.exception.TooManyAttemptsException
     *                                                                                     compte
     *                                                                                     temporairement
     *                                                                                     verrouillé
     */
    AuthResponse login(LoginRequest request);

    /**
     * Échange un refresh token valide contre un nouvel accessToken ET un nouveau
     * refresh token
     * (rotation : l'ancien devient inutilisable). Évite à l'utilisateur de se
     * reconnecter
     * quand son accessToken expire.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.InvalidRefreshTokenException
     *                                                                                      token
     *                                                                                      inconnu,
     *                                                                                      expiré,
     *                                                                                      déjà
     *                                                                                      utilisé
     *                                                                                      ou
     *                                                                                      utilisateur
     *                                                                                      supprimé
     */
    AuthResponse refresh(RefreshRequest request);

    /**
     * Déconnecte l'utilisateur en révoquant sa session (tous les refresh tokens
     * associés).
     * Sans erreur si le token est inconnu : appeler deux fois le logout est sans
     * danger.
     */
    void logout(String refreshToken);
}