package ci.architectjuniors.kobapay.wallet.mapper;

import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

/** Génère les DTO de portefeuille à partir des données de l’entité persistée. */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletMapper {

    /** Résout le propriétaire par son identifiant sans renvoyer sa relation JPA. */
    @Mapping(target = "userId", source = "user.id")
    WalletResponse toResponse(Wallet wallet);

    /** Expose uniquement l’identifiant, le montant et la devise du solde. */
    @Mapping(target = "walletId", source = "id")
    WalletBalanceResponse toBalance(Wallet wallet);
}
