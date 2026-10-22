package ci.architectesjuniors.koba_pay.transaction.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {
    Page<TransactionEntity> findByWalletIdOrderByCreatedAtDesc(Long walletId, Pageable pageable);

    Optional<TransactionEntity> findByReference(UUID reference);

    boolean existsByWalletId(Long walletId);

    boolean existsByIdAndWalletUserId(Long id, Long userId);

    boolean existsByReferenceAndWalletUserId(UUID reference, Long userId);

    @Query("""
        SELECT t FROM TransactionEntity t
        JOIN t.wallet w
        JOIN w.user u
        WHERE (:type IS NULL OR t.type = :type)
          AND (:term = ''
               OR LOWER(CAST(t.reference AS string)) LIKE :term
               OR LOWER(CONCAT(u.lastName, ' ', u.firstName)) LIKE :term
               OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE :term)
        """)
    Page<TransactionEntity> search(@Param("type") TransactionType type,
                                   @Param("term") String term,
                                   Pageable pageable);

    /** Both legs of a transfer (debit and credit). */
    List<TransactionEntity> findAllByTransferReference(UUID transferReference);

    /** Wallet ids only (no entity loaded), used to lock the wallets before reading anything. */
    @Query("select t.wallet.id from TransactionEntity t where t.transferReference = :transferReference")
    List<Long> findWalletIdsByTransferReference(@Param("transferReference") UUID transferReference);

    /** Most recent transaction of a wallet (id breaks ties on identical timestamps). */
    Optional<TransactionEntity> findFirstByWalletIdOrderByCreatedAtDescIdDesc(Long walletId);
}