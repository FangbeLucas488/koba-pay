package ci.architectesjuniors.koba_pay.wallet.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import ci.architectesjuniors.koba_pay.common.mapper.MapStructConfig;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

@Mapper(config = MapStructConfig.class)
public interface WalletMapper {

    @Mapping(target = "userId", source = "user.id")
    WalletResponse toResponse(WalletEntity wallet);

    @Mapping(target = "walletId", source = "id")
    WalletBalanceResponse toBalance(WalletEntity wallet);
}
