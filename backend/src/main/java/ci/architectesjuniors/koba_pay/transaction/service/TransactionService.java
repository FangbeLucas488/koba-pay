package ci.architectesjuniors.koba_pay.transaction.service;

import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;

/**
 * Logique métier des transactions. C'est le SEUL point d'entrée qui modifie le
 * solde d'un portefeuille (dépôt / retrait).
 */
public interface TransactionService {

    /**
     * Crée une transaction et met à jour le solde du portefeuille de façon atomique.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException      portefeuille inconnu
     * @throws ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException   retrait supérieur au solde
     */
    TransactionResponse create(TransactionCreateRequest request);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException transaction inconnue */
    TransactionResponse getById(Long id);

    /** @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException référence inconnue */
    TransactionResponse getByReference(UUID reference);

    PageResponse<TransactionResponse> findAll(String search, TransactionType type, Pageable pageable);

    /**
     * Historique d'un portefeuille, du plus récent au plus ancien.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException portefeuille inconnu
     */
    PageResponse<TransactionResponse> findByWallet(Long walletId, Pageable pageable);

    /**
     * Met à jour le libellé uniquement : montant, type et solde sont immuables.
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException transaction inconnue
     */
    TransactionResponse updateDescription(Long id, TransactionUpdateRequest request);

    /**
     * Supprime une transaction non aboutie (PENDING ou FAILED).
     *
     * @throws ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException transaction inconnue
     * @throws ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException     transaction SUCCESS (immuable)
     */
    void delete(Long id);
}
