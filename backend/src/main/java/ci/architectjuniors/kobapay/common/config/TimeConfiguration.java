package ci.architectjuniors.kobapay.common.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Centralise l’horloge UTC utilisée par les services métier pour dater les opérations. */
@Configuration
public class TimeConfiguration {

    /** Fournit une horloge injectable et remplaçable par une horloge déterministe en test. */
    @Bean
    public Clock applicationClock() {
        return Clock.systemUTC();
    }
}
