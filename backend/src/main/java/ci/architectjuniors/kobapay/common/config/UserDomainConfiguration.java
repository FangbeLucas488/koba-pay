// Registers domain collaborators that do not need persistence-aware component scanning.
package ci.architectjuniors.kobapay.common.config;

// Constructs the user phone canonicalizer used by registration.
import ci.architectjuniors.kobapay.user.service.PhoneNumberNormalizer;
// Registers the domain collaborator as a Spring-managed bean.
import org.springframework.context.annotation.Bean;
// Marks the class as application configuration.
import org.springframework.context.annotation.Configuration;

/** Provides the stateless phone normalization policy to the user service. */
@Configuration
public class UserDomainConfiguration {
    /** Creates the user phone normalizer bean. */
    @Bean
    public PhoneNumberNormalizer phoneNumberNormalizer() {
        // Shares the pure canonicalizer across all registration requests.
        return new PhoneNumberNormalizer();
    }
}
