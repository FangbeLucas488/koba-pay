package ci.architectesjuniors.koba_pay.transfer.dto;

import java.math.BigDecimal;

import ci.architectesjuniors.koba_pay.common.validation.Patterns;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Money transfer from the authenticated user to another KobaPay user")
public record TransferRequest(
        @Schema(description = "Ivorian mobile number of the recipient, who must already have a KobaPay account. "
                + "The +225 or 00225 prefix is optional.", example = "0701020304") @NotBlank(message = "Le numéro du destinataire est obligatoire") @Pattern(regexp = Patterns.PHONE_CI, message = "Numéro ivoirien invalide") String recipientPhoneNumber,

        @Schema(description = "Amount in XOF (integer, minimum 1)", example = "5000") @NotNull(message = "Le montant est obligatoire") @DecimalMin(value = "1", message = "Le montant minimum est de 1 XOF") @Digits(integer = 19, fraction = 0, message = "Le montant doit être un entier (XOF n'a pas de centimes)") BigDecimal amount,

        @Schema(description = "Optional note shown on both sides of the transfer", example = "Rent for October") @Size(max = 255, message = "Le libellé ne doit pas dépasser 255 caractères") String description) {
}
