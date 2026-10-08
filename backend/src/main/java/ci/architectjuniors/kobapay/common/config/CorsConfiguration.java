 // Garde la politique du navigateur dans l’infrastructure partagée au lieu de dupliquer les règles d’origine dans les contrôleurs.
package ci.architectjuniors.kobapay.common.config;

// Injecte la seule origine frontend configurée pour cet environnement.
import org.springframework.beans.factory.annotation.Value;
// Expose cette classe comme configuration d’infrastructure Spring MVC.
import org.springframework.context.annotation.Configuration;
// Fournit le registre utilisé pour définir les routes et méthodes cross-origin.
import org.springframework.web.servlet.config.annotation.CorsRegistry;
// Permet la personnalisation MVC partagée sans ajouter de dépendance de sécurité.
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Limite les requêtes du navigateur de développement à l’origine Angular configurée. */
@Configuration
public class CorsConfiguration implements WebMvcConfigurer {
    // Stocke l’origine du navigateur spécifique à l’environnement sans la coder en dur dans les classes de route.
    private final String allowedOrigin;

    /** Reçoit l’origine configurée pour que les environnements locaux et déployés puissent utiliser des valeurs distinctes. */
    public CorsConfiguration(@Value("${kobapay.cors.allowed-origin}") String allowedOrigin) {
        // Conserve la valeur utilisée par le mapping CORS MVC ci-dessous.
        this.allowedOrigin = allowedOrigin;
    }

    /** Applique une politique CORS centralisée à toutes les routes API versionnées au fur et à mesure de l’ajout des modules. */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Limite le partage navigateur aux chemins API plutôt qu’aux routes statiques ou de gestion.
        registry.addMapping("/api/**")
                // Autorise le serveur Angular de développement configuré ou une origine de déploiement explicite.
                .allowedOrigins(allowedOrigin)
                // Autorise les requêtes normales de lecture/écriture ainsi que les vérifications preflight du navigateur.
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                // Autorise la négociation de contenu standard ainsi que les en-têtes d’autorisation futurs.
                .allowedHeaders("*")
                // Met en cache la permission preflight brièvement pour réduire les aller-retours du navigateur en développement.
                .maxAge(3600);
    }
}
