// Définit le corps JSON validé accepté par le point d’entrée d’inscription du profil.
package ci.architectjuniors.kobapay.user.dto;

// Refuse les valeurs manquantes ou composées uniquement d’espaces au niveau de la requête HTTP.
import jakarta.validation.constraints.NotBlank;
// Limite les noms de profil et les détails de contact à des longueurs prises en charge par la base.
import jakarta.validation.constraints.Size;
// Valide la syntaxe de l’e-mail avant que le service n’ouvre une transaction de base.
import jakarta.validation.constraints.Email;

/** Porte les champs du profil appartenant au client ; l’identité et la date d’inscription restent du côté serveur. */
public record CreateUserRequest(
        // Exige un prénom et le borne à la taille de la colonne de la table utilisateur.
        @NotBlank(message = "First name is required.")
        @Size(max = 80, message = "First name must not exceed 80 characters.")
        String firstName,
        // Exige un nom et le borne à la taille de la colonne de la table utilisateur.
        @NotBlank(message = "Last name is required.")
        @Size(max = 80, message = "Last name must not exceed 80 characters.")
        String lastName,
        // Exige un numéro de téléphone tout en laissant la canonicalisation spécifique au pays au niveau du domaine.
        @NotBlank(message = "Phone number is required.")
        @Size(max = 32, message = "Phone number must not exceed 32 characters.")
        String phoneNumber,
        // Exige une adresse e-mail valide et bornée pour le contact du profil.
        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be a valid email address.")
        @Size(max = 254, message = "Email must not exceed 254 characters.")
        String email
) {}
