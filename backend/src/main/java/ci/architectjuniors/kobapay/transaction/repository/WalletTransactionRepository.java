package ci.architectjuniors.kobapay.transaction.repository;

import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès à l’historique immuable des mouvements d’un portefeuille. */
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, UUID> {
    List<WalletTransaction> findByWallet_IdOrderByCreatedAtDescIdDesc(UUID walletId);
}
