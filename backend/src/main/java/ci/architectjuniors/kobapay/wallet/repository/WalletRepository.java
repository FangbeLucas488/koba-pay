// Encapsule les requêtes de persistance du portefeuille et le verrou de ligne utilisé pour les mutations.
package ci.architectjuniors.kobapay.wallet.repository;

// Importe l’entité portefeuille possédée par le module portefeuille.
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
// Déclare un verrou pessimiste pour les mises à jour sérialisées du solde.
import jakarta.persistence.LockModeType;
// Utilise les valeurs optionnelles pour les recherches de portefeuille qui peuvent ne pas exister.
import java.util.Optional;
// Porte les identifiants UUID dans les méthodes du dépôt.
import java.util.UUID;
// Fournit les opérations JPA standard du dépôt.
import org.springframework.data.jpa.repository.JpaRepository;
// Applique le verrou de ligne de la base au portefeuille sélectionné.
import org.springframework.data.jpa.repository.Lock;
// Déclare un JPQL explicite pour la recherche verrouillée du portefeuille.
import org.springframework.data.jpa.repository.Query;
// Lie un argument UUID nommé dans la requête JPQL.
import org.springframework.data.repository.query.Param;

/** Fournit les lectures de propriété utilisateur et la récupération de portefeuille sûre en concurrence. */
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    /** Trouve le portefeuille unique appartenant à un utilisateur enregistré. */
    Optional<Wallet> findByUser_Id(UUID userId);

    /** Verrouille la ligne du portefeuille jusqu’à la fin de la transaction environnante. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select wallet from Wallet wallet where wallet.id = :walletId")
    Optional<Wallet> findByIdForUpdate(@Param("walletId") UUID walletId);
}
