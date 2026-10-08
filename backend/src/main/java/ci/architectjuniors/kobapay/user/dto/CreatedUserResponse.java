// Définit le petit résultat d’inscription utilisé par le flux Angular d’onboarding existant.
package ci.architectjuniors.kobapay.user.dto;

// Porte les identifiants utilisateur et portefeuille nouvellement générés dans la réponse de création.
import java.util.UUID;

/** Retourne les deux ressources créées de manière atomique pendant l’inscription. */
public record CreatedUserResponse(
        // Permet au client de naviguer vers le profil et le tableau de bord du portefeuille.
        UUID userId,
        // Permet aux clients de référencer le portefeuille provisionné automatiquement.
        UUID walletId
) {}
