
package ci.architectesjuniors.koba_pay.transaction.service;

import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;

/**
 * Transaction business logic. This is the ONLY entry point for modifying
 * a wallet balance (deposit / withdrawal).
 */
public interface TransactionService {

    /**
     * Creates a transaction and atomically updates the wallet balance.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException      unknown wallet
     * @throws ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException   withdrawal exceeding the balance
     */
    TransactionResponse create(TransactionCreateRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown transaction */
    TransactionResponse getById(Long id);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown reference */
    TransactionResponse getByReference(UUID reference);

    PageResponse<TransactionResponse> findAll(String search, TransactionType type, Pageable pageable);

    /**
     * Wallet transaction history, from newest to oldest.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet
     */
    PageResponse<TransactionResponse> findByWallet(Long walletId, Pageable pageable);

    /**
     * Updates the description only: the amount, type, and balance are immutable.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown transaction
     */
    TransactionResponse updateDescription(Long id, TransactionUpdateRequest request);

    /**
     * Deletes an unsuccessful transaction (PENDING or FAILED).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown transaction
     * @throws ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException     SUCCESS transaction (immutable)
     */
    void delete(Long id);
}
