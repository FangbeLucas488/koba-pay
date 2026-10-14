package ci.architectjuniors.kobapay.transaction.mapper;

import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Génère la réponse de journal sans exposer les relations persistées du portefeuille. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletTransactionMapper {

    /** Convertit l’identifiant de portefeuille lié et copie les détails immuables de l’écriture. */
    @Mapping(target = "walletId", source = "wallet.id")
    WalletTransactionResponse toResponse(WalletTransaction transaction);
}
