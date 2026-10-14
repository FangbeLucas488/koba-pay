package ci.architectjuniors.kobapay.wallet.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Portefeuille exposé à l’API avec l’identifiant du propriétaire plutôt que son entité. */
@Getter
@AllArgsConstructor
public class WalletResponse {

    private final UUID id;
    private final UUID userId;
    private final BigDecimal balance;
    private final String currency;
    private final Instant createdAt;
}
