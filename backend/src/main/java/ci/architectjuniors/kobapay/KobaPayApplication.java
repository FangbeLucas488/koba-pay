package ci.architectjuniors.kobapay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Point d’entrée Spring Boot et racine du scan des composants de Koba-Pay. */
@SpringBootApplication
public class KobaPayApplication {
    public static void main(String[] args) {
        SpringApplication.run(KobaPayApplication.class, args);
    }
}
