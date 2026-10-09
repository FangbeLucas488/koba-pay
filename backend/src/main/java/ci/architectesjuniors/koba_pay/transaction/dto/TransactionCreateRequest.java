package ci.architectesjuniors.koba_pay.transaction.dto;

import java.math.BigDecimal;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Création d'une transaction (dépôt ou retrait) sur un portefeuille")
public record TransactionCreateRequest(
        @Schema(description = "Identifiant du portefeuille", example = "1")
        @NotNull(message = "Le portefeuille est obligatoire") Long walletId,

        @Schema(description = "Type d'opération", example = "DEPOSIT")
        @NotNull(message = "Le type de transaction est obligatoire") TransactionType type,

        @Schema(description = "Montant en XOF (entier, minimum 1)", example = "5000")
        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "1", message = "Le montant minimum est de 1 XOF")
        @Digits(integer = 19, fraction = 0, message = "Le montant doit être un entier (XOF n'a pas de centimes)") BigDecimal amount,

        @Schema(description = "Libellé facultatif", example = "Dépôt Orange Money")
        @Size(max = 255, message = "Le libellé ne doit pas dépasser 255 caractères") String description) {
}
