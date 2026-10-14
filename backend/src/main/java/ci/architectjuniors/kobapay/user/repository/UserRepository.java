package ci.architectjuniors.kobapay.user.repository;

import ci.architectjuniors.kobapay.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

/** Requêtes de persistance du profil et contrôle d’unicité du numéro canonique. */
public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByPhoneNumber(String phoneNumber);
}
