package ci.architectesjuniors.koba_pay.auth.dto;

import ci.architectesjuniors.koba_pay.user.dto.UserResponse;

/**
 * Réponse renvoyée après register, login ou refresh.
 *
 * @param accessToken  JWT court (1h) à envoyer dans l'en-tête "Authorization:
 *                     Bearer ..."
 * @param tokenType    toujours "Bearer"
 * @param expiresIn    durée de vie de l'accessToken, en secondes
 * @param user         profil de l'utilisateur (null lors d'un refresh : le
 *                     client l'a déjà)
 * @param refreshToken jeton long (30 jours) à stocker côté client. Il sert
 *                     UNIQUEMENT à obtenir
 *                     un nouvel accessToken via POST /api/v1/auth/refresh. Il
 *                     change à chaque usage.
 */
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user,
        String refreshToken) {
}