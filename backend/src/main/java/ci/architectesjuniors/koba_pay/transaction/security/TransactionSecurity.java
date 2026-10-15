package ci.architectesjuniors.koba_pay.transaction.security;

import java.util.UUID;

import ci.architectesjuniors.koba_pay.common.security.AuthUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;

@Component("transactionSecurity")
@RequiredArgsConstructor
public class TransactionSecurity {

    private final TransactionRepository transactionRepository;

    public boolean isOwner(Long transactionId, Authentication authentication) {
        return authentication.getPrincipal() instanceof AuthUser user
                && transactionRepository.existsByIdAndWalletUserId(transactionId, user.id());
    }

    public boolean isOwnerByReference(UUID reference, Authentication authentication) {
        return authentication.getPrincipal() instanceof AuthUser user
                && transactionRepository.existsByReferenceAndWalletUserId(reference, user.id());
    }
}