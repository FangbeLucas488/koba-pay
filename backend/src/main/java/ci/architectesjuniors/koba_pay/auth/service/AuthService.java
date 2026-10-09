package ci.architectesjuniors.koba_pay.auth.service;

import ci.architectesjuniors.koba_pay.auth.dto.AuthResponse;
import ci.architectesjuniors.koba_pay.auth.dto.LoginRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RegisterRequest;

public interface AuthService {

    /**
     * Crée le compte (rôle USER) et son portefeuille (0 XOF), puis connecte
     * l'utilisateur.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException téléphone
     *                                                                                    ou
     *                                                                                    email
     *                                                                                    déjà
     *                                                                                    utilisé
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authentifie par téléphone ou email.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.InvalidCredentialsException identifiants
     *                                                                                     invalides
     *                                                                                     (message
     *                                                                                     volontairement
     *                                                                                     générique)
     * @throws ci.architectesjuniors.koba_pay.common.exception.TooManyAttemptsException    compte
     *                                                                                     temporairement
     *                                                                                     verrouillé
     */
    AuthResponse login(LoginRequest request);
}