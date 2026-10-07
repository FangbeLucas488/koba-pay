package ci.architectesjuniors.koba_pay.transaction.mapper;

import org.springframework.stereotype.Component;

import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;

@Component
public class TransactionMapper {

    public TransactionResponse toResponse(TransactionEntity t) {
        return new TransactionResponse(t.getId(), t.getReference(), t.getWallet().getId(), t.getType(),
                t.getStatus(), t.getAmount(), t.getBalanceAfter(), t.getDescription(), t.getCreatedAt());
    }
}
