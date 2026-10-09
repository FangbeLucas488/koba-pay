package ci.architectesjuniors.koba_pay.auth.service;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Paramètres du refresh token (préfixe "app.refresh-token" dans
 * application.yml).
 */
@ConfigurationProperties(prefix = "app.refresh-token")
public record RefreshTokenProperties(@DefaultValue("30d") Duration expiration) {
}