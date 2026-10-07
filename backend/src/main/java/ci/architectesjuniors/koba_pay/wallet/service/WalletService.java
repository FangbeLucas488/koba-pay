package ci.architectesjuniors.koba_pay.wallet.service;

import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;

/**
 * Logique métier des portefeuilles. La création est automatique (à la création
 * de l'utilisateur) et la suppression suit celle de l'utilisateur.
 */
public interface WalletService {

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException portefeuille inconnu */
    WalletResponse getById(Long id);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException aucun portefeuille pour cet utilisateur */
    WalletResponse getByUserId(Long userId);

    PageResponse<WalletResponse> findAll(Pageable pageable);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException portefeuille inconnu */
    WalletBalanceResponse getBalance(Long id);

    /**
     * Crédite le portefeuille (dépôt).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException portefeuille inconnu
     */
    TransactionResponse deposit(Long id, WalletOperationRequest request);

    /**
     * Débite le portefeuille (retrait).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException    portefeuille inconnu
     * @throws ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException solde insuffisant
     */
    TransactionResponse withdraw(Long id, WalletOperationRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException portefeuille inconnu */
    PageResponse<TransactionResponse> getTransactions(Long id, Pageable pageable);
}
