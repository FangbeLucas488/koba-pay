// Définit une réponse de solde ciblée pour les clients n’ayant pas besoin des métadonnées du portefeuille.
package ci.architectjuniors.kobapay.wallet.dto;

// Utilise l’arithmétique décimale pour toutes les valeurs financières persistées.
import java.math.BigDecimal;
// Identifie le portefeuille dont le solde est rapporté.
import java.util.UUID;

/** Retourne l’identifiant du portefeuille, son solde exact et sa devise. */
public record WalletBalanceResponse(
        // Identifie la ressource de solde.
        UUID walletId,
        // Retourne le solde XOF actuel en unités entières.
        BigDecimal balance,
        // Nomme la devise pour éviter un affichage ambigu des montants.
        String currency
) {}
