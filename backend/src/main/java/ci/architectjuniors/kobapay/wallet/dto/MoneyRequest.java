package ci.architectjuniors.kobapay.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Montant entier positif et description facultative d’un dépôt ou d’un retrait. */
@Schema(description = "Données d’un mouvement simulé en francs CFA.")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MoneyRequest {

    @Schema(description = "Montant positif entier en XOF, limité à 19 chiffres.", example = "25000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Le montant est obligatoire.")
    @DecimalMin(value = "0", inclusive = false, message = "Le montant doit être supérieur à zéro.")
    @Digits(integer = 19, fraction = 0, message = "Le montant doit être un nombre entier de francs CFA, limité à 19 chiffres.")
    private BigDecimal amount;

    @Schema(description = "Libellé facultatif visible dans l’historique.", example = "Épargne du mois")
    @Size(max = 240, message = "Le libellé ne peut pas dépasser 240 caractères.")
    private String description;
}
