// Définit une entrée XOF valide et entière pour les dépôts et retraits.
package ci.architectjuniors.kobapay.wallet.dto;

// Refuse les montants de transaction manquants à la frontière API.
import jakarta.validation.constraints.NotNull;
// Refuse les valeurs nulles, zéro et négatives.
import jakarta.validation.constraints.DecimalMin;
// Refuse les unités XOF fractionnaires et borne la précision financière.
import jakarta.validation.constraints.Digits;
// Limite les descriptions optionnelles à la taille de colonne de la base.
import jakarta.validation.constraints.Size;
// Utilise l’arithmétique décimale exacte plutôt que les types flottants.
import java.math.BigDecimal;

/** Porte le montant et la description optionnelle d’une mutation de portefeuille. */
public record MoneyRequest(
        // Exige une valeur XOF positive et entière.
        @NotNull(message = "Amount is required.")
        @DecimalMin(value = "0", inclusive = false, message = "Amount must be greater than zero.")
        @Digits(integer = 19, fraction = 0, message = "Amount must be a whole XOF amount.")
        BigDecimal amount,
        // Autorise une description nullable tout en contraignant sa longueur persistée.
        @Size(max = 240, message = "Description must not exceed 240 characters.")
        String description
) {}
