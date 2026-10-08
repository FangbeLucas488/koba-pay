 // Ancre le scanning des composants pour lancer le monolithe modulaire comme une seule application Spring.
package ci.architectjuniors.kobapay;

// Fournit le lanceur d’application programmatique de Spring Boot.
import org.springframework.boot.SpringApplication;
// Active le scan des composants et la configuration automatique pour la base backend.
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Démarre l’application Koba-Pay mono-processus et son infrastructure partagée. */
@SpringBootApplication
public class KobaPayApplication {
    /** Démarre Spring pour initialiser la configuration locale, la persistance et l’infrastructure web. */
    public static void main(String[] args) {
        // Exécute l’application intégrée sans introduire un module déployable séparé.
        SpringApplication.run(KobaPayApplication.class, args);
    }
}
