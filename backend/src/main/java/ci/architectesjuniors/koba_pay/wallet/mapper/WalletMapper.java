package ci.architectesjuniors.koba_pay.wallet.mapper;

import org.springframework.stereotype.Component;

import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

@Component
public class WalletMapper {

    public WalletResponse toResponse(WalletEntity w) {
        return new WalletResponse(w.getId(), w.getUser().getId(), w.getBalance(), w.getCurrency(), w.getCreatedAt());
    }

    public WalletBalanceResponse toBalance(WalletEntity w) {
        return new WalletBalanceResponse(w.getId(), w.getBalance(), w.getCurrency());
    }
}
