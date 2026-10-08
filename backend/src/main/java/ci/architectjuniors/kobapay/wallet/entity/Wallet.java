// Stocke le portefeuille XOF unique associé à un utilisateur enregistré.
package ci.architectjuniors.kobapay.wallet.entity;

// Mappe l’identité du portefeuille et de l’utilisateur via JPA.
import ci.architectjuniors.kobapay.user.entity.User;
// Définit les colonnes de base et la précision pour les soldes XOF.
import jakarta.persistence.Column;
// Génère les identifiants UUID pour les nouvelles lignes de portefeuille.
import jakarta.persistence.GeneratedValue;
// Sélectionne la stratégie UUID JPA.
import jakarta.persistence.GenerationType;
// Marque cette classe pour la persistance relationnelle.
import jakarta.persistence.Entity;
// Déclare la relation de propriété portefeuille-utilisateur.
import jakarta.persistence.FetchType;
// Mappe la référence utilisateur vers une clé étrangère unique du portefeuille.
import jakarta.persistence.JoinColumn;
// Identifie un portefeuille par utilisateur avec une association one-to-one.
import jakarta.persistence.OneToOne;
// Définit la table du portefeuille et la contrainte d’unicité de base.
import jakarta.persistence.Table;
// Nomme la contrainte d’unicité de base pour la propriété utilisateur.
import jakarta.persistence.UniqueConstraint;
// Attribue l’horodatage de création avant insertion si absent.
import jakarta.persistence.PrePersist;
// Marque l’UUID du portefeuille comme clé primaire.
import jakarta.persistence.Id;
// Permet le versionnement optimiste géré par la base en complément du verrou pessimiste du portefeuille.
import jakarta.persistence.Version;
// Représente les valeurs XOF en unités entières sans erreur de virgule flottante binaire.
import java.math.BigDecimal;
// Enregistre la création du portefeuille comme un instant UTC.
import java.time.Instant;
// Utilise les UUID pour les identifiants de ressource du portefeuille.
import java.util.UUID;

/** Représente le solde stocké spécifique à la devise d’un utilisateur. */
@Entity
@Table(name = "wallets", uniqueConstraints = @UniqueConstraint(name = "uk_wallets_user_id", columnNames = "user_id"))
public class Wallet {
    // Identifie ce portefeuille dans les routes API et les enregistrements de journal.
    @Id
    // Permet à Hibernate de générer un UUID pour chaque nouveau portefeuille.
    @GeneratedValue(strategy = GenerationType.UUID)
    // Maintient l’identifiant immuable après la première persistance.
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // Commence à zéro à l’insertion puis augmente lorsque Hibernate met à jour cette ligne.
    @Version
    // Correspond à la colonne version non nulle déjà présente dans la table PostgreSQL wallets.
    @Column(name = "version", nullable = false)
    private long version;

    // Associe le portefeuille à son seul propriétaire utilisateur.
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    // Crée une clé étrangère unique non nulle vers le profil utilisateur.
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Stocke le XOF sous forme décimale entière avec précision financière sûre.
    @Column(name = "balance", nullable = false, precision = 19, scale = 0)
    private BigDecimal balance = BigDecimal.ZERO;

    // Enregistre le code devise ISO supporté par le portefeuille.
    @Column(name = "currency", nullable = false, length = 3, updatable = false)
    private String currency = "XOF";

    // Stocke l’horodatage de création généré par le serveur indépendamment du fuseau horaire local.
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Fournit le constructeur protégé sans argument requis par JPA. */
    protected Wallet() {
        // Permet à Hibernate de matérialiser les lignes sans exposer la construction de persistance aux clients.
    }

    /** Crée un portefeuille XOF à solde nul pour son utilisateur propriétaire. */
    public Wallet(User user) {
        // Associe le portefeuille au profil juste inscrit.
        this.user = user;
        // Garantit que les nouveaux portefeuilles démarrent à zéro XOF exactement.
        this.balance = BigDecimal.ZERO;
        // Attribue la devise requise plutôt que de faire confiance à l’entrée client.
        this.currency = "XOF";
    }

    /** Assigne un horodatage serveur juste avant l’insertion d’une nouvelle ligne de portefeuille. */
    @PrePersist
    private void assignCreatedAt() {
        // Conserve un instant préassigné uniquement pour un usage de persistance contrôlé.
        if (createdAt == null) {
            // Capture le temps courant comme instant absolu.
            createdAt = Instant.now();
        }
    }

    /** Retourne l’UUID généré utilisé par les routes de portefeuille. */
    public UUID getId() { return id; }

    /** Retourne l’utilisateur propriétaire pour le mapping API dans une transaction. */
    public User getUser() { return user; }

    /** Retourne le solde stocké en utilisant l’arithmétique décimale. */
    public BigDecimal getBalance() { return balance; }

    /** Met à jour le solde géré après une opération verrouillée réussie. */
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    /** Retourne la devise fixe à XOF pour chaque portefeuille. */
    public String getCurrency() { return currency; }

    /** Retourne l’instant de création du portefeuille généré par le serveur. */
    public Instant getCreatedAt() { return createdAt; }
}
