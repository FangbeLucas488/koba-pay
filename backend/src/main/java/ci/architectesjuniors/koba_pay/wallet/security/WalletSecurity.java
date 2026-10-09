package ci.architectesjuniors.koba_pay.wallet.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import ci.architectesjuniors.koba_pay.common.security.AuthUser;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Component("walletSecurity")
@RequiredArgsConstructor
public class WalletSecurity {

    private final WalletRepository walletRepository;

    public boolean isOwner(Long walletId, Authentication authentication) {
        return authentication != null
                && authentication.getPrincipal() instanceof AuthUser user
                && walletRepository.existsByIdAndUserId(walletId, user.id());
    }
}