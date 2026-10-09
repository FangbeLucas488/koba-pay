package ci.architectesjuniors.koba_pay.wallet.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

public interface WalletRepository extends JpaRepository<WalletEntity, Long> {

    Optional<WalletEntity> findByUserId(Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);
}