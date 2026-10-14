package ci.architectjuniors.kobapay.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Autorise l’application Angular locale à appeler les routes HTTP de l’API. */
@Configuration
public class CorsConfiguration implements WebMvcConfigurer {
    private final String allowedOrigin;

    public CorsConfiguration(@Value("${kobapay.cors.allowed-origin}") String allowedOrigin) {
        this.allowedOrigin = allowedOrigin;
    }

    /** Limite le partage inter-origines à l’origine configurée et aux routes API. */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigin)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
