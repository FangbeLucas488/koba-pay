// Définit la représentation publique du portefeuille sans renvoyer d’entités JPA.
package ci.architectjuniors.kobapay.wallet.dto;

// Utilise des valeurs décimales exactes pour les montants XOF entiers dans les réponses JSON.
import java.math.BigDecimal;
// Fournit l’horodatage de création du portefeuille.
import java.time.Instant;
// Expose les identifiants sous forme de chaînes UUID stables via la sérialisation JSON.
import java.util.UUID;

/** Retourne la propriété du portefeuille, le solde actuel, la devise et l’heure de création. */
public record WalletResponse(
        // Identifie la ressource portefeuille.
        UUID id,
        // Identifie le profil propriétaire de ce portefeuille.
        UUID userId,
        // Retourne le solde actuellement persistant sans conversion en flottant.
        BigDecimal balance,
        // Retourne la devise du portefeuille.
        String currency,
        // Retourne l’instant de création généré par le serveur.
        Instant createdAt
) {}
