package ci.architectesjuniors.koba_pay.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Autorise le front Angular (autre origine : localhost:4200) à appeler l'API.
 *
 * Pourquoi c'est nécessaire : un navigateur bloque par défaut les requêtes
 * JavaScript vers un
 * autre domaine/port que celui de la page. Avant un POST avec en-tête
 * Authorization, il envoie
 * d'abord une requête "preflight" (OPTIONS) pour demander la permission au
 * serveur. Cette
 * classe définit ce que le serveur répond.
 *
 * Les origines autorisées se règlent avec la propriété app.cors.allowed-origins
 * (liste séparée par des virgules), jamais en dur : en production, mets l'URL
 * réelle du front.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public CorsConfig(@Value("${app.cors.allowed-origins:http://localhost:4200}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**") // uniquement l'API (Swagger est servi par le même serveur, pas concerné)
                .allowedOrigins(allowedOrigins) // jamais "*" : on liste les fronts de confiance
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type", "Accept")
                // Par défaut le navigateur cache la plupart des en-têtes de réponse au
                // JavaScript.
                // Le front a besoin de Retry-After pour afficher "réessaie dans 15 min" (erreur
                // 429).
                .exposedHeaders("Retry-After")
                .maxAge(3600); // le navigateur mémorise la réponse preflight 1h (moins de requêtes OPTIONS)
        // allowCredentials non activé : on utilise un jeton Bearer, pas de cookies.
    }
}