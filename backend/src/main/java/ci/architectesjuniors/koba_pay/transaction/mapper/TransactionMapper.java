package ci.architectesjuniors.koba_pay.transaction.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import ci.architectesjuniors.koba_pay.common.mapper.MapStructConfig;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCounterparty;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

@Mapper(config = MapStructConfig.class)
public interface TransactionMapper {

    /**
     * {@code counterparty} and {@code transferReference} stay null for a regular
     * deposit or withdrawal.
     */
    @Mapping(target = "walletId", source = "wallet.id")
    @Mapping(target = "counterparty", source = "counterpartyWallet")
    @Mapping(target = "ownerName",
            expression = "java(transaction.getWallet().getUser().getLastName() + \" \" + transaction.getWallet().getUser().getFirstName())")
    TransactionResponse toResponse(TransactionEntity transaction);

    /**
     * Exposes only the identity of the other party, never its email or wallet
     * balance.
     */
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "lastName", source = "user.lastName")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "phoneNumber", source = "user.phoneNumber")
    TransactionCounterparty toCounterparty(WalletEntity wallet);
}
