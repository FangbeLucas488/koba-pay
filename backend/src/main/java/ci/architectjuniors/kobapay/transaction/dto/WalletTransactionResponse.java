package ci.architectjuniors.kobapay.transaction.dto;

import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Détail public d’une écriture avec le montant, les soldes d’audit et sa référence. */
@Getter
@AllArgsConstructor
public class WalletTransactionResponse {

    private final UUID id;
    private final UUID walletId;
    private final WalletTransactionType type;
    private final BigDecimal amount;
    private final BigDecimal balanceBefore;
    private final BigDecimal balanceAfter;
    private final Instant createdAt;
    private final String description;
    private final String reference;
}
