// Defines accurate API-wide documentation metadata for the modular monolith.
package ci.architectjuniors.kobapay.common.config;

// Supplies the root OpenAPI annotation consumed by springdoc.
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
// Describes the public API title, version, and scope.
import io.swagger.v3.oas.annotations.info.Info;
// Registers API metadata as application configuration.
import org.springframework.context.annotation.Configuration;

/** Publishes stable API identity and the currently implemented resource domains. */
@Configuration
@OpenAPIDefinition(
        // Identifies the API contract for Swagger UI and generated clients.
        info = @Info(
                // Gives the API a stable display name.
                title = "Koba-Pay API",
                // Versions the REST contract independently from the Maven artifact.
                version = "v1",
                // Describes the implemented profile, wallet, and ledger endpoints.
                description = "Koba-Pay modular monolith API for user registration, XOF wallets, and wallet transaction history."
        )
)
public class OpenApiConfiguration {
}
