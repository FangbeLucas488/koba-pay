package ci.architectesjuniors.koba_pay.user.dto;

import ci.architectesjuniors.koba_pay.common.validation.Patterns;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "Création d'un utilisateur par un administrateur")
public record UserRequest(
        @Schema(example = "Kouassi") @NotBlank @Size(max = 100)
        @Pattern(regexp = Patterns.PERSON_NAME, message = "Nom invalide (lettres, espaces, - et ' uniquement)") String lastName,

        @Schema(example = "Yoann") @NotBlank @Size(max = 100)
        @Pattern(regexp = Patterns.PERSON_NAME, message = "Prénom invalide (lettres, espaces, - et ' uniquement)") String firstName,

        @Schema(example = "0701020304", description = "Mobile ivoirien (01/05/07), préfixe +225 ou 00225 optionnel")
        @NotBlank @Pattern(regexp = Patterns.PHONE_CI, message = "Numéro ivoirien invalide") String phoneNumber,

        @Schema(example = "yoann@kobapay.ci") @NotBlank @Size(max = 150)
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[a-zA-Z]{2,}$", message = "Email invalide") String email,

        @Schema(description = "8 à 64 caractères, au moins une lettre et un chiffre", example = "Secret123",
                accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Pattern(regexp = Patterns.PASSWORD, message = "Mot de passe : 8 à 64 caractères ASCII, avec au moins une lettre et un chiffre") String password,

        @Schema(description = "Rôle attribué au compte", example = "USER") @NotNull Role role) {

        @Override
        public String toString() {
                return "UserCreateRequest[email=" + email + ", phoneNumber=" + phoneNumber + ", role=" + role + ", password=***]";
        }
}