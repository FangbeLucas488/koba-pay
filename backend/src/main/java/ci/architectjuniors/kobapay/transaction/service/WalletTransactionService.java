package ci.architectjuniors.kobapay.transaction.service;

import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
import ci.architectjuniors.kobapay.transaction.entity.WalletTransaction;
import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
import ci.architectjuniors.kobapay.transaction.mapper.WalletTransactionMapper;
import ci.architectjuniors.kobapay.transaction.repository.WalletTransactionRepository;
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Crée les écritures d’audit et expose l’historique sans retourner les entités JPA. */
@Service
@RequiredArgsConstructor
public class WalletTransactionService {

    private final WalletTransactionRepository repository;
    private final WalletTransactionMapper mapper;
    private final Clock applicationClock;

    /** Enregistre un mouvement réussi avec sa référence et son horodatage serveur. */
    @Transactional
    public WalletTransactionResponse record(Wallet wallet, WalletTransactionType type, BigDecimal amount,
            BigDecimal balanceBefore, BigDecimal balanceAfter, String description) {
        String normalizedDescription = description == null || description.isBlank() ? null : description.trim();
        String reference = "KP-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        WalletTransaction transaction = new WalletTransaction(
                wallet, type, amount, balanceBefore, balanceAfter, normalizedDescription, reference);
        transaction.setCreatedAt(applicationClock.instant());
        return mapper.toResponse(repository.save(transaction));
    }

    /** Retourne les écritures du portefeuille de la plus récente à la plus ancienne. */
    @Transactional(readOnly = true)
    public List<WalletTransactionResponse> history(UUID walletId) {
        return repository.findByWallet_IdOrderByCreatedAtDescIdDesc(walletId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
