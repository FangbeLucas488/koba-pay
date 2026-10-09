package ci.architectesjuniors.koba_pay.common.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

@Configuration
public class OpenApiConfig {

        @Bean
        public OpenAPI kobaPayOpenApi(@Value("${koba-pay.api.version:0.2.0}") String version,
                        @Value("${koba-pay.api.server-url:http://localhost:8080}") String serverUrl) {
                return new OpenAPI()
                                .info(new Info()
                                                .title("Koba-Pay API")
                                                .version(version)
                                                .description("""
                                                                API REST de la Super-App Mobile Money Koba-Pay.
                                                                Montants exprimés en XOF (FCFA, sans décimales).
                                                                Numéros de téléphone au format Côte d'Ivoire : +225 suivi de 10 chiffres.""")
                                                .contact(new Contact().name("Équipe Koba-Pay")))
                                .servers(List.of(new Server().url(serverUrl)
                                                .description("Serveur de l'environnement courant")))
                                .addSecurityItem(new io.swagger.v3.oas.models.security.SecurityRequirement()
                                                .addList("bearerAuth"))
                                .components(new io.swagger.v3.oas.models.Components().addSecuritySchemes("bearerAuth",
                                                new io.swagger.v3.oas.models.security.SecurityScheme()
                                                                .type(io.swagger.v3.oas.models.security.SecurityScheme.Type.HTTP)
                                                                .scheme("bearer").bearerFormat("JWT")))
                                .tags(List.of(
                                                new Tag().name("Users").description("Gestion des utilisateurs"),
                                                new Tag().name("Wallets").description(
                                                                "Portefeuilles, solde, dépôts et retraits"),
                                                new Tag().name("Transactions").description(
                                                                "Historique et gestion des transactions")));
        }
}
