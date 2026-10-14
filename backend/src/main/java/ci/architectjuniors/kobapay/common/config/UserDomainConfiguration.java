package ci.architectjuniors.kobapay.common.config;

import ci.architectjuniors.kobapay.user.service.PhoneNumberNormalizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Enregistre les services du domaine utilisateur qui ne sont pas des composants Spring. */
@Configuration
public class UserDomainConfiguration {
    /** Fournit le normaliseur partagé par les opérations utilisateur. */
    @Bean
    public PhoneNumberNormalizer phoneNumberNormalizer() {
        return new PhoneNumberNormalizer();
    }
}
