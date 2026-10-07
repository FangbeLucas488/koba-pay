package ci.architectesjuniors.koba_pay.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Transaction sur un portefeuille")
public record TransactionResponse(
        @Schema(example = "100") Long id,
        @Schema(description = "Référence unique publique", example = "3f2b8c1e-5d4a-4e9b-8a7c-1d2e3f4a5b6c") UUID reference,
        @Schema(example = "1") Long walletId,
        TransactionType type,
        TransactionStatus status,
        @Schema(description = "Montant en XOF", example = "5000") BigDecimal amount,
        @Schema(description = "Solde du portefeuille après l'opération", example = "15000") BigDecimal balanceAfter,
        @Schema(example = "Dépôt Orange Money") String description,
        Instant createdAt) {
}
