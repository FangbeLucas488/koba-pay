// Convertit les entités utilisateur en DTO de transport stables à la frontière API.
package ci.architectjuniors.kobapay.user.mapper;

// Utilise la requête d’inscription comme type d’entrée validé.
import ci.architectjuniors.kobapay.user.dto.CreateUserRequest;
// Utilise le DTO de profil renvoyé par les endpoints de lecture.
import ci.architectjuniors.kobapay.user.dto.UserResponse;
// Mappe l’entité de domaine utilisateur sans l’exposer via REST.
import ci.architectjuniors.kobapay.user.entity.User;

/** Sépare les représentations HTTP de la logique de persistance et de service. */
public class UserMapper {
    /** Crée un mapper sans état car la conversion du profil est déterministe. */
    public UserMapper() {
        // Ne nécessite aucune dépendance car le mapping ne contient aucune recherche externe.
    }

    /** Construit une entité de profil à partir des champs validés et d’un numéro de téléphone canonique. */
    public User toEntity(CreateUserRequest request, String canonicalPhoneNumber) {
        // Supprime les espaces libres au niveau de persistance pour normaliser les valeurs du profil.
        return new User(
                // Retire les espaces au début et à la fin du prénom.
                request.firstName().trim(),
                // Retire les espaces au début et à la fin du nom de famille.
                request.lastName().trim(),
                // Persiste uniquement le numéro de téléphone normalisé produit par le service métier.
                canonicalPhoneNumber,
                // Retire les espaces autour de l’e-mail sans changer sa casse.
                request.email().trim()
        );
    }

    /** Copie les champs sûrs du profil dans la représentation de réponse publique. */
    public UserResponse toResponse(User user) {
        // Ne mappe aucune relation d’entité, donc la réponse ne peut pas déclencher de sérialisation lazy-load.
        return new UserResponse(
                // Inclut l’identifiant généré nécessaire aux clients de ressource.
                user.getId(),
                // Inclut le prénom du profil.
                user.getFirstName(),
                // Inclut le nom de famille du profil.
                user.getLastName(),
                // Inclut la représentation canonique du téléphone.
                user.getPhoneNumber(),
                // Inclut l’e-mail de contact validé.
                user.getEmail(),
                // Inclut l’instant d’inscription généré par le serveur.
                user.getRegistrationDate()
        );
    }
}
