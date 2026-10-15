package ci.architectesjuniors.koba_pay.transaction.repository;

import java.util.Optional;
import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {
    Page<TransactionEntity> findByWalletIdOrderByCreatedAtDesc(Long walletId, Pageable pageable);

    Optional<TransactionEntity> findByReference(UUID reference);

    boolean existsByWalletId(Long walletId);

    boolean existsByIdAndWalletUserId(Long id, Long userId);

    boolean existsByReferenceAndWalletUserId(UUID reference, Long userId);
}