package ci.architectesjuniors.koba_pay.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionServiceImpl;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;

/**
 * Tests unitaires de {@link TransactionServiceImpl}.
 *
 * <h3>Pourquoi cette classe est la plus importante à tester</h3>
 * C'est le SEUL endroit du projet qui modifie le solde d'un portefeuille.
 * Une erreur ici = de l'argent faux. On teste donc le calcul du solde dans
 * tous les cas (dépôt, retrait, retrait exact, retrait trop élevé, enchaînement)
 * et les règles de suppression.
 *
 * <h3>Rappel des outils</h3>
 * <ul>
 *   <li>{@code @Mock} : faux repository, aucune vraie base de données ;</li>
 *   <li>{@code ArgumentCaptor} : récupère l'objet réellement passé à {@code save()} pour l'inspecter ;</li>
 *   <li>Schéma de chaque test : Given (préparation) / When (action) / Then (vérification).</li>
 * </ul>
 *
 * Lancer uniquement cette classe : {@code ./mvnw test -Dtest=TransactionServiceImplTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionServiceImpl")
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletRepository walletRepository;

    private TransactionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TransactionServiceImpl(transactionRepository, walletRepository, new TransactionMapper());
    }

    // ------------------------------------------------------------------
    // Utilitaire : portefeuille id=1 avec le solde demandé (en XOF)
    // ------------------------------------------------------------------
    private WalletEntity wallet(String balance) {
        WalletEntity wallet = new WalletEntity();
        wallet.setId(1L);
        wallet.setBalance(new BigDecimal(balance));
        return wallet;
    }

    // ------------------------------------------------------------------
    // Utilitaire : transaction "telle qu'elle serait en base" avec le statut demandé
    // ------------------------------------------------------------------
    private TransactionEntity transaction(TransactionStatus status) {
        TransactionEntity tx = new TransactionEntity();
        tx.setId(100L);
        tx.setWallet(wallet("1000"));
        tx.setType(TransactionType.DEPOSIT);
        tx.setStatus(status);
        tx.setAmount(new BigDecimal("500"));
        tx.setBalanceAfter(new BigDecimal("1000"));
        tx.setDescription("Dépôt");
        tx.setCreatedAt(Instant.now());
        return tx;
    }

    // ------------------------------------------------------------------
    // Utilitaire : programme save() pour qu'il se comporte comme JPA,
    // c'est-à-dire renvoyer l'entité reçue avec un id attribué (100).
    // ------------------------------------------------------------------
    private void stubSave() {
        when(transactionRepository.save(any(TransactionEntity.class))).thenAnswer(inv -> {
            TransactionEntity saved = inv.getArgument(0);
            saved.setId(100L);
            return saved;
        });
    }

    // ==================================================================
    //  CRÉATION : DÉPÔT
    // ==================================================================

    @Test
    @DisplayName("create DEPOSIT : augmente le solde et renvoie le solde après opération")
    void create_deposit_shouldIncreaseBalance() {
        // GIVEN : un portefeuille à 1000 XOF
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        stubSave();

        // WHEN : on dépose 500 XOF
        TransactionResponse response = service.create(
                new TransactionCreateRequest(1L, TransactionType.DEPOSIT, new BigDecimal("500"), "Dépôt"));

        // THEN : 1000 + 500 = 1500, sur le portefeuille ET dans la réponse
        assertThat(wallet.getBalance()).isEqualByComparingTo("1500");
        assertThat(response.balanceAfter()).isEqualByComparingTo("1500");
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(response.walletId()).isEqualTo(1L);
        assertThat(response.reference()).isNotNull();       // UUID public généré
    }

    @Test
    @DisplayName("create : enregistre une transaction SUCCESS rattachée au bon portefeuille")
    void create_shouldSaveTransactionWithExpectedFields() {
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        stubSave();

        service.create(new TransactionCreateRequest(1L, TransactionType.DEPOSIT, new BigDecimal("500"), "Salaire"));

        // On capture l'entité réellement envoyée à save() pour contrôler chaque champ.
        ArgumentCaptor<TransactionEntity> captor = ArgumentCaptor.forClass(TransactionEntity.class);
        verify(transactionRepository).save(captor.capture());
        TransactionEntity saved = captor.getValue();

        assertThat(saved.getWallet()).isSameAs(wallet);
        assertThat(saved.getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(saved.getAmount()).isEqualByComparingTo("500");
        assertThat(saved.getBalanceAfter()).isEqualByComparingTo("1500");
        assertThat(saved.getDescription()).isEqualTo("Salaire");
    }

    // ==================================================================
    //  CRÉATION : RETRAIT
    // ==================================================================

    @Test
    @DisplayName("create WITHDRAWAL : diminue le solde")
    void create_withdrawal_shouldDecreaseBalance() {
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        stubSave();

        TransactionResponse response = service.create(
                new TransactionCreateRequest(1L, TransactionType.WITHDRAWAL, new BigDecimal("400"), null));

        assertThat(wallet.getBalance()).isEqualByComparingTo("600");       // 1000 - 400
        assertThat(response.balanceAfter()).isEqualByComparingTo("600");
        assertThat(response.type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(response.description()).isNull();                       // libellé facultatif
    }

    @Test
    @DisplayName("create WITHDRAWAL : autorise de retirer exactement tout le solde (cas limite)")
    void create_withdrawal_shouldAllowEmptyingTheWallet() {
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        stubSave();

        service.create(new TransactionCreateRequest(1L, TransactionType.WITHDRAWAL, new BigDecimal("1000"), null));

        assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("create WITHDRAWAL : refuse 1 XOF de plus que le solde (cas limite)")
    void create_withdrawal_shouldFailWhenOneXofTooMuch() {
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        assertThatThrownBy(() -> service.create(
                new TransactionCreateRequest(1L, TransactionType.WITHDRAWAL, new BigDecimal("1001"), null)))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("create WITHDRAWAL : solde insuffisant => exception, solde inchangé, rien d'enregistré")
    void create_withdrawal_shouldFailWhenBalanceIsInsufficient() {
        WalletEntity wallet = wallet("100");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        assertThatThrownBy(() -> service.create(
                new TransactionCreateRequest(1L, TransactionType.WITHDRAWAL, new BigDecimal("500"), null)))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Solde insuffisant");

        // Le solde n'a pas bougé et aucune transaction n'a été sauvegardée.
        assertThat(wallet.getBalance()).isEqualByComparingTo("100");
        verify(transactionRepository, never()).save(any());
    }

    // ==================================================================
    //  CRÉATION : ENCHAÎNEMENT ET ERREURS
    // ==================================================================

    @Test
    @DisplayName("create : enchaîner dépôt puis retrait donne le bon solde final")
    void create_shouldChainOperationsCorrectly() {
        // Le même objet wallet est renvoyé aux deux appels : le solde évolue d'une opération à l'autre.
        WalletEntity wallet = wallet("1000");
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        stubSave();

        TransactionResponse first = service.create(
                new TransactionCreateRequest(1L, TransactionType.DEPOSIT, new BigDecimal("500"), null));
        TransactionResponse second = service.create(
                new TransactionCreateRequest(1L, TransactionType.WITHDRAWAL, new BigDecimal("200"), null));

        assertThat(first.balanceAfter()).isEqualByComparingTo("1500");    // 1000 + 500
        assertThat(second.balanceAfter()).isEqualByComparingTo("1300");   // 1500 - 200
        assertThat(wallet.getBalance()).isEqualByComparingTo("1300");
    }

    @Test
    @DisplayName("create : lève ResourceNotFoundException si le portefeuille n'existe pas")
    void create_shouldFailWhenWalletIsUnknown() {
        when(walletRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(
                new TransactionCreateRequest(99L, TransactionType.DEPOSIT, new BigDecimal("500"), null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(transactionRepository, never()).save(any());
    }

    // ==================================================================
    //  LECTURE
    // ==================================================================

    @Test
    @DisplayName("getById : retourne la transaction avec tous ses champs")
    void getById_shouldReturnTransaction() {
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(transaction(TransactionStatus.SUCCESS)));

        TransactionResponse response = service.getById(100L);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.walletId()).isEqualTo(1L);
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);
    }

    @Test
    @DisplayName("getById : lève ResourceNotFoundException si la transaction n'existe pas")
    void getById_shouldThrowWhenUnknown() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getByReference : retrouve la transaction par son UUID public")
    void getByReference_shouldReturnTransaction() {
        TransactionEntity tx = transaction(TransactionStatus.SUCCESS);
        when(transactionRepository.findByReference(tx.getReference())).thenReturn(Optional.of(tx));

        TransactionResponse response = service.getByReference(tx.getReference());

        assertThat(response.reference()).isEqualTo(tx.getReference());
    }

    @Test
    @DisplayName("getByReference : lève ResourceNotFoundException si la référence est inconnue")
    void getByReference_shouldThrowWhenUnknown() {
        UUID reference = UUID.randomUUID();
        when(transactionRepository.findByReference(reference)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByReference(reference))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("findAll : convertit la page d'entités en page de DTOs")
    void findAll_shouldMapPage() {
        Pageable pageable = PageRequest.of(0, 10);
        when(transactionRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(transaction(TransactionStatus.SUCCESS)), pageable, 1));

        PageResponse<TransactionResponse> page = service.findAll(pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("findByWallet : retourne l'historique d'un portefeuille existant")
    void findByWallet_shouldReturnHistory() {
        Pageable pageable = PageRequest.of(0, 20);
        when(walletRepository.existsById(1L)).thenReturn(true);
        when(transactionRepository.findByWalletIdOrderByCreatedAtDesc(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(transaction(TransactionStatus.SUCCESS)), pageable, 1));

        PageResponse<TransactionResponse> page = service.findByWallet(1L, pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).walletId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("findByWallet : lève ResourceNotFoundException si le portefeuille n'existe pas")
    void findByWallet_shouldThrowWhenWalletIsUnknown() {
        when(walletRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.findByWallet(99L, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class);

        // Inutile d'interroger les transactions d'un portefeuille qui n'existe pas.
        verify(transactionRepository, never()).findByWalletIdOrderByCreatedAtDesc(any(), any());
    }

    // ==================================================================
    //  MISE À JOUR DU LIBELLÉ
    // ==================================================================

    @Test
    @DisplayName("updateDescription : change uniquement le libellé (montant et solde intacts)")
    void updateDescription_shouldChangeOnlyDescription() {
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(transaction(TransactionStatus.SUCCESS)));

        TransactionResponse response = service.updateDescription(100L, new TransactionUpdateRequest("Nouveau libellé"));

        assertThat(response.description()).isEqualTo("Nouveau libellé");
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.balanceAfter()).isEqualByComparingTo("1000");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
    }

    @Test
    @DisplayName("updateDescription : lève ResourceNotFoundException si la transaction n'existe pas")
    void updateDescription_shouldThrowWhenUnknown() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateDescription(99L, new TransactionUpdateRequest("x")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    //  SUPPRESSION
    // ==================================================================

    @Test
    @DisplayName("delete : autorise la suppression d'une transaction PENDING")
    void delete_shouldRemovePendingTransaction() {
        TransactionEntity pending = transaction(TransactionStatus.PENDING);
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(pending));

        service.delete(100L);

        verify(transactionRepository).delete(pending);
    }

    @Test
    @DisplayName("delete : autorise la suppression d'une transaction FAILED")
    void delete_shouldRemoveFailedTransaction() {
        TransactionEntity failed = transaction(TransactionStatus.FAILED);
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(failed));

        service.delete(100L);

        verify(transactionRepository).delete(failed);
    }

    @Test
    @DisplayName("delete : refuse de supprimer une transaction SUCCESS (immuable)")
    void delete_shouldRefuseSuccessfulTransaction() {
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(transaction(TransactionStatus.SUCCESS)));

        assertThatThrownBy(() -> service.delete(100L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("immuable");

        verify(transactionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("delete : lève ResourceNotFoundException si la transaction n'existe pas")
    void delete_shouldThrowWhenUnknown() {
        when(transactionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(transactionRepository, never()).delete(any());
    }
}
