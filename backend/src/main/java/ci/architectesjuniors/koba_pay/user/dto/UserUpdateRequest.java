package ci.architectesjuniors.koba_pay.user.dto;

import ci.architectesjuniors.koba_pay.common.validation.Patterns;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Données de mise à jour complète d'un utilisateur (PUT). Le mot de passe n'est pas modifiable ici.")
public record UserUpdateRequest(
        @Schema(description = "Nom de famille", example = "Kouassi", maxLength = 100)
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères") String lastName,

        @Schema(description = "Prénom", example = "Yoann", maxLength = 100)
        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères") String firstName,

        @Schema(description = "Téléphone au format Côte d'Ivoire : +225 suivi de 10 chiffres (unique)",
                example = "+2250712345678", pattern = "^\\+225\\d{10}$")
        @NotBlank(message = "Le numéro de téléphone est obligatoire")
        @Pattern(regexp = Patterns.PHONE_CI, message = "Format attendu : +225 suivi de 10 chiffres") String phoneNumber,

        @Schema(description = "Adresse email (unique, stockée en minuscules)",
                example = "yoann@mail.ci", maxLength = 255)
        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "Email invalide")
        @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères") String email,

        @Schema(description = "Rôle du compte. Un administrateur ne peut pas retirer son propre rôle ADMIN.",
                example = "USER", allowableValues = {"USER", "ADMIN"})
        @NotNull(message = "Le rôle est obligatoire") Role role) {
}