package ci.architectjuniors.kobapay.wallet.dto;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Réponse compacte destinée aux écrans qui affichent uniquement le solde. */
@Getter
@AllArgsConstructor
public class WalletBalanceResponse {

    private final UUID walletId;
    private final BigDecimal balance;
    private final String currency;
}
