package ci.architectjuniors.kobapay.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

/** Fournit le titre, la version et la description affichés dans Swagger UI. */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Koba-Pay API",
                version = "1.0.0",
                description = "API de démonstration Koba-Pay : profils, portefeuilles XOF et historique des mouvements."
        ),
        tags = {
                @Tag(name = "Profils", description = "Création et consultation des profils utilisateur."),
                @Tag(name = "Portefeuilles", description = "Consultation du solde, dépôts, retraits et historique XOF.")
        }
)
public class OpenApiConfiguration {
}
