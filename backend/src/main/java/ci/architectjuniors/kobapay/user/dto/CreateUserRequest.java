package ci.architectjuniors.kobapay.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Données reçues pour inscrire un profil; elles sont validées avant l’appel au service. */
@Schema(description = "Coordonnées requises pour créer un profil Koba-Pay.")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {

    @Schema(description = "Prénom du titulaire.", example = "Aïcha")
    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 80, message = "Le prénom ne peut pas dépasser 80 caractères.")
    private String firstName;

    @Schema(description = "Nom du titulaire.", example = "Koné")
    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 80, message = "Le nom ne peut pas dépasser 80 caractères.")
    private String lastName;

    @Schema(description = "Numéro mobile ivoirien; les espaces et préfixes courants sont acceptés.", example = "+225 07 12 34 56 78")
    @NotBlank(message = "Le numéro de téléphone est obligatoire.")
    @Size(max = 32, message = "Le numéro ne peut pas dépasser 32 caractères.")
    private String phoneNumber;

    @Schema(description = "Adresse e-mail de contact.", example = "aicha.kone@example.com")
    @NotBlank(message = "L’adresse e-mail est obligatoire.")
    @Email(message = "L’adresse e-mail doit être valide.")
    @Size(max = 254, message = "L’adresse e-mail ne peut pas dépasser 254 caractères.")
    private String email;
}
