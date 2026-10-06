package ci.architectesjuniors.koba_pay.transaction.repository;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<TransactionEntity, Long> {
    Page<TransactionEntity> findByWalletIdOrderByCreatedAtDesc(Long walletId, Pageable pageable);
}