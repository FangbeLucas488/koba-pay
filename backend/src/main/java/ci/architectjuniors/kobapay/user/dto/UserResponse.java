// Définit la représentation publique du profil sans renvoyer une entité JPA.
package ci.architectjuniors.kobapay.user.dto;

// Fournit des valeurs d’horodatage d’inscription immuables aux clients API.
import java.time.Instant;
// Porte un identifiant de profil sans exposer les relations de persistance.
import java.util.UUID;

/** Retourne uniquement les champs dont les clients ont besoin pour afficher un profil enregistré. */
public record UserResponse(
        // Identifie le profil pour les requêtes API de suivi.
        UUID id,
        // Affiche le prénom du profil.
        String firstName,
        // Affiche le nom de famille du profil.
        String lastName,
        // Affiche le numéro mobile canonique stocké par le service.
        String phoneNumber,
        // Affiche l’e-mail de contact validé.
        String email,
        // Indique quand l’inscription s’est terminée côté serveur.
        Instant registrationDate
) {}
