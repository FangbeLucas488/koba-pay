// Stocke un client Koba-Pay enregistré sans exposer les détails de persistance aux clients REST.
package ci.architectjuniors.kobapay.user.entity;

// Représente une entité de base de données gérée par Jakarta Persistence.
import jakarta.persistence.Column;
// Attribue des identifiants générés lorsqu’un nouvel utilisateur est persisté.
import jakarta.persistence.GeneratedValue;
// Sélectionne la stratégie UUID prise en charge par Hibernate.
import jakarta.persistence.GenerationType;
// Marque la classe comme entité persistante.
import jakarta.persistence.Entity;
// Définit la table persistante et les contraintes uniques nommées.
import jakarta.persistence.Table;
// Nomme la contrainte unique du téléphone pour que les collisions base restent identifiables.
import jakarta.persistence.UniqueConstraint;
// Fournit le hook de cycle de vie avant insertion pour l’heure d’inscription générée côté serveur.
import jakarta.persistence.PrePersist;
// Identifie la clé primaire UUID.
import jakarta.persistence.Id;
// Stocke les instants de manière cohérente entre les fuseaux horaires de la base et de l’application.
import java.time.Instant;
// Identifie les lignes utilisateur de manière cohérente entre déploiements distribués.
import java.util.UUID;

/** Représente un profil inscrit et ses détails d’identité immuables. */
@Entity
@Table(
        // Sépare la table du profil utilisateur des autres domaines du monolithe modulaire.
        name = "users",
        // Applique l’unicité du téléphone dans la base même lorsque des requêtes concurrentes se disputent.
        uniqueConstraints = @UniqueConstraint(name = "uk_users_phone_number", columnNames = "phone_number")
)
public class User {
    // Identifie le profil avec une clé globale stable.
    @Id
    // Permet à Hibernate de créer l’UUID lorsque l’entité est d’abord persistée.
    @GeneratedValue(strategy = GenerationType.UUID)
    // Mappe l’identifiant vers une colonne de base concise.
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // Stocke le prénom du client après trim des espaces de la requête.
    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    // Stocke le nom de famille du client après trim des espaces de la requête.
    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    // Stocke uniquement le format canonique +225 pour que des entrées téléphoniques équivalentes se rejoignent.
    @Column(name = "phone_number", nullable = false, length = 14)
    private String phoneNumber;

    // Stocke l’e-mail de contact validé sans l’exposer via les APIs de persistance.
    @Column(name = "email", nullable = false, length = 254)
    private String email;

    // Enregistre l’heure d’inscription en UTC comme valeur immuable détenue par le serveur.
    @Column(name = "registration_date", nullable = false, updatable = false)
    private Instant registrationDate;

    /** Fournit le constructeur protégé sans argument requis par la matérialisation JPA. */
    protected User() {
        // Laisse le remplissage des champs à Hibernate pour les entités chargées depuis la base.
    }

    /** Crée un profil à partir des entrées validées et normalisées du service. */
    public User(String firstName, String lastName, String phoneNumber, String email) {
        // Stocke le prénom déjà nettoyé transmis par l’appelant.
        this.firstName = firstName;
        // Stocke le nom de famille déjà nettoyé transmis par l’appelant.
        this.lastName = lastName;
        // Stocke le numéro de téléphone canonique Côte d’Ivoire.
        this.phoneNumber = phoneNumber;
        // Stocke l’adresse e-mail validée de l’appelant.
        this.email = email;
    }

    /** Assigne l’heure d’inscription juste avant la première persistance si elle est absente. */
    @PrePersist
    private void assignRegistrationDate() {
        // Utilise l’horloge du serveur et n’accepte jamais une date d’inscription fournie par le client.
        if (registrationDate == null) {
            // Stocke l’instant courant indépendamment du fuseau horaire local du serveur.
            registrationDate = Instant.now();
        }
    }

    /** Retourne l’UUID utilisé par les ressources API et les relations de portefeuille. */
    public UUID getId() { return id; }

    /** Retourne le prénom validé du profil pour le mapping de réponse. */
    public String getFirstName() { return firstName; }

    /** Retourne le nom de famille validé du profil pour le mapping de réponse. */
    public String getLastName() { return lastName; }

    /** Retourne le numéro de téléphone canonique utilisé pour les contrôles d’unicité. */
    public String getPhoneNumber() { return phoneNumber; }

    /** Retourne l’e-mail validé du profil pour le mapping de réponse. */
    public String getEmail() { return email; }

    /** Retourne l’instant d’inscription généré par le serveur pour le mapping de réponse. */
    public Instant getRegistrationDate() { return registrationDate; }
}
