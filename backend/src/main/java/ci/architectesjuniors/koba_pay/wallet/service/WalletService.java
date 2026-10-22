package ci.architectesjuniors.koba_pay.wallet.service;

import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;

/**
 * Wallet business logic. Wallet creation is automatic (when the user is created),
 * and wallet deletion follows user deletion.
 */
public interface WalletService {

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet */
    WalletResponse getById(Long id);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException no wallet found for this user */
    WalletResponse getByUserId(Long userId);

    PageResponse<WalletResponse> findAll(Pageable pageable);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet */
    WalletBalanceResponse getBalance(Long id);

    /**
     * Credits the wallet (deposit).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet
     */
    TransactionResponse deposit(Long id, WalletOperationRequest request);

    /**
     * Debits the wallet (withdrawal).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet
     * @throws ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException insufficient balance
     */
    TransactionResponse withdraw(Long id, WalletOperationRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException unknown wallet */
    PageResponse<TransactionResponse> getTransactions(Long id, Pageable pageable);
}