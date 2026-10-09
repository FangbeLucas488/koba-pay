package ci.architectesjuniors.koba_pay.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Données d'un utilisateur (création et mise à jour complète)")
public record UserRequest(
        @Schema(description = "Nom de famille", example = "Kouassi")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères") String lastName,

        @Schema(description = "Prénom", example = "Yoann")
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères") String firstName,

        @Schema(description = "Téléphone au format Côte d'Ivoire : +225 suivi de 10 chiffres", example = "+2250712345678")
        @NotBlank(message = "Le numéro de téléphone est obligatoire")
        @Pattern(regexp = "^\\+225\\d{10}$", message = "Format attendu : +225 suivi de 10 chiffres") String phoneNumber,

        @Schema(description = "Adresse email (unique, stockée en minuscules)", example = "yoann@mail.ci")
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Email invalide")
        @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères") String email) {
}
