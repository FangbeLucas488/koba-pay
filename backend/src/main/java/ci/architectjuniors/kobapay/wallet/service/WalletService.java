package ci.architectjuniors.kobapay.wallet.service;

import ci.architectjuniors.kobapay.transaction.dto.WalletTransactionResponse;
import ci.architectjuniors.kobapay.transaction.entity.WalletTransactionType;
import ci.architectjuniors.kobapay.transaction.service.WalletTransactionService;
import ci.architectjuniors.kobapay.user.entity.User;
import ci.architectjuniors.kobapay.wallet.dto.MoneyRequest;
import ci.architectjuniors.kobapay.wallet.dto.WalletBalanceResponse;
import ci.architectjuniors.kobapay.wallet.dto.WalletResponse;
import ci.architectjuniors.kobapay.wallet.entity.Wallet;
import ci.architectjuniors.kobapay.wallet.exception.InsufficientFundsException;
import ci.architectjuniors.kobapay.wallet.exception.InvalidMoneyAmountException;
import ci.architectjuniors.kobapay.wallet.exception.WalletBalanceLimitExceededException;
import ci.architectjuniors.kobapay.wallet.exception.WalletNotFoundException;
import ci.architectjuniors.kobapay.wallet.mapper.WalletMapper;
import ci.architectjuniors.kobapay.wallet.repository.WalletRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applique les règles de solde et conserve chaque mutation dans le journal du portefeuille. */
@Service
@RequiredArgsConstructor
public class WalletService {

    private static final int MAX_XOF_INTEGER_DIGITS = 19;

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;
    private final WalletTransactionService transactionService;
    private final Clock applicationClock;

    /** Crée le portefeuille XOF initial et fixe sa date côté service avant persistance. */
    @Transactional
    public UUID createForUser(User user) {
        Wallet wallet = new Wallet(user);
        wallet.setCreatedAt(applicationClock.instant());
        return walletRepository.saveAndFlush(wallet).getId();
    }

    /** Recherche le portefeuille unique associé au profil fourni. */
    @Transactional(readOnly = true)
    public WalletResponse getByUserId(UUID userId) {
        return walletRepository.findByUser_Id(userId)
                .map(walletMapper::toResponse)
                .orElseThrow(WalletNotFoundException::new);
    }

    /** Recherche un portefeuille par son identifiant public. */
    @Transactional(readOnly = true)
    public WalletResponse getById(UUID walletId) {
        return walletRepository.findById(walletId)
                .map(walletMapper::toResponse)
                .orElseThrow(WalletNotFoundException::new);
    }

    /** Retourne le solde courant sans exposer les données du journal. */
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        return walletRepository.findById(walletId)
                .map(walletMapper::toBalance)
                .orElseThrow(WalletNotFoundException::new);
    }

    /** Crédite le portefeuille et écrit l’opération correspondante atomiquement. */
    @Transactional
    public WalletTransactionResponse deposit(UUID walletId, MoneyRequest request) {
        return applyMovement(walletId, request, WalletTransactionType.DEPOSIT);
    }

    /** Débite uniquement un solde suffisant et écrit le retrait correspondant. */
    @Transactional
    public WalletTransactionResponse withdraw(UUID walletId, MoneyRequest request) {
        return applyMovement(walletId, request, WalletTransactionType.WITHDRAWAL);
    }

    /** Retourne les opérations réussies dans l’ordre défini par le dépôt transactionnel. */
    @Transactional(readOnly = true)
    public List<WalletTransactionResponse> history(UUID walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException();
        }
        return transactionService.history(walletId);
    }

    /** Verrouille le portefeuille et applique le solde et l’écriture comptable atomiquement. */
    private WalletTransactionResponse applyMovement(UUID walletId, MoneyRequest request, WalletTransactionType type) {
        BigDecimal amount = validatedAmount(request);
        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(WalletNotFoundException::new);
        BigDecimal before = wallet.getBalance();
        BigDecimal after = resultingBalance(before, amount, type);
        wallet.setBalance(after);
        return transactionService.record(wallet, type, amount, before, after, request.getDescription());
    }

    /** Revalide le contrat à la frontière métier, même pour les appels hors contrôleur HTTP. */
    private BigDecimal validatedAmount(MoneyRequest request) {
        if (request == null || !isPositiveWholeXof(request.getAmount())) {
            throw new InvalidMoneyAmountException();
        }
        return request.getAmount().setScale(0, RoundingMode.UNNECESSARY);
    }

    /** Calcule le prochain solde et bloque les retraits ou soldes hors limites. */
    private BigDecimal resultingBalance(BigDecimal balance, BigDecimal amount, WalletTransactionType type) {
        BigDecimal result = switch (type) {
            case DEPOSIT -> balance.add(amount);
            case WITHDRAWAL -> {
                if (amount.compareTo(balance) > 0) {
                    throw new InsufficientFundsException();
                }
                yield balance.subtract(amount);
            }
        };
        if (result.precision() > MAX_XOF_INTEGER_DIGITS) {
            throw new WalletBalanceLimitExceededException();
        }
        return result;
    }

    /** Accepte uniquement un montant positif, entier et représentable par la colonne SQL. */
    private boolean isPositiveWholeXof(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return false;
        }
        try {
            return amount.setScale(0, RoundingMode.UNNECESSARY).precision() <= MAX_XOF_INTEGER_DIGITS;
        } catch (ArithmeticException invalidFraction) {
            return false;
        }
    }
}
