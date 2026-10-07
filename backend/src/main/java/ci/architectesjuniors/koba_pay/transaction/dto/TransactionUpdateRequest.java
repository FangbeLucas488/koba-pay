package ci.architectesjuniors.koba_pay.transaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Mise à jour d'une transaction : seul le libellé est modifiable")
public record TransactionUpdateRequest(
        @Schema(description = "Nouveau libellé", example = "Dépôt salaire octobre")
        @Size(max = 255, message = "Le libellé ne doit pas dépasser 255 caractères") String description) {
}
