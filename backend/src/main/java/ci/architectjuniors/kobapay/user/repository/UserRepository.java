// Encapsule les requêtes de persistance requises par le service applicatif utilisateur.
package ci.architectjuniors.kobapay.user.repository;

// Importe l’entité profil possédée par le module utilisateur.
import ci.architectjuniors.kobapay.user.entity.User;
// Utilise l’abstraction CRUD standard de Spring Data.
import org.springframework.data.jpa.repository.JpaRepository;
// Fournit les identifiants UUID aux méthodes de requête Spring Data.
import java.util.UUID;

/** Stocke les utilisateurs et prend en charge les contrôles d’unicité canonique du téléphone. */
public interface UserRepository extends JpaRepository<User, UUID> {
    /** Vérifie si un numéro de téléphone normalisé en Côte d’Ivoire est déjà enregistré. */
    boolean existsByPhoneNumber(String phoneNumber);
}
