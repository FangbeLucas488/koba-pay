package ci.architectesjuniors.koba_pay.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.mapper.WalletMapper;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import ci.architectesjuniors.koba_pay.wallet.service.WalletServiceImpl;

/**
 * Tests unitaires de {@link WalletServiceImpl}.
 *
 * <h3>Rappel du rôle de ce service</h3>
 * Le WalletService sert de "façade" : il lit les portefeuilles, mais pour tout
 * ce qui MODIFIE le solde (dépôt, retrait) il délègue au
 * {@link TransactionService}, seul endroit autorisé à toucher au solde.
 * Beaucoup de tests ci-dessous vérifient donc cette délégation.
 *
 * <h3>Rappel des outils</h3>
 * <ul>
 * <li>{@code @Mock} : faux objet piloté par le test (aucune base de données)
 * ;</li>
 * <li>{@code when(...).thenReturn(...)} : programme la réponse d'un mock ;</li>
 * <li>{@code verify(...)} : vérifie qu'une méthode d'un mock a bien été appelée
 * ;</li>
 * <li>Schéma de chaque test : Given (préparation) / When (action) / Then
 * (vérification).</li>
 * </ul>
 *
 * Lancer uniquement cette classe :
 * {@code ./mvnw test -Dtest=WalletServiceImplTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WalletServiceImpl")
class WalletServiceImplTest {

    // Faux repository des portefeuilles (lecture uniquement dans ce service).
    @Mock
    private WalletRepository walletRepository;

    // Faux service des transactions : on vérifie qu'on lui délègue les opérations.
    @Mock
    private TransactionService transactionService;

    private WalletServiceImpl service;

    @BeforeEach
    void setUp() {
        // WalletMapper est un simple convertisseur : on utilise l'implémentation générée par MapStruct.
        service = new WalletServiceImpl(walletRepository, transactionService,
                Mappers.getMapper(WalletMapper.class));
    }

    // ------------------------------------------------------------------
    // Utilitaire : portefeuille id=1, appartenant à l'utilisateur id=5, solde 2500
    // XOF
    // ------------------------------------------------------------------
    private WalletEntity wallet() {
        UserEntity user = new UserEntity();
        user.setId(5L);

        WalletEntity wallet = new WalletEntity();
        wallet.setId(1L);
        wallet.setUser(user);
        wallet.setBalance(new BigDecimal("2500"));
        wallet.setCreatedAt(Instant.now());
        return wallet;
    }

    // ------------------------------------------------------------------
    // Utilitaire : fausse réponse du TransactionService
    // ------------------------------------------------------------------
    private TransactionResponse transactionResponse(TransactionType type) {
        return new TransactionResponse(100L, UUID.randomUUID(), 1L, type, TransactionStatus.SUCCESS,
                new BigDecimal("1000"), new BigDecimal("3500"), "test", Instant.now(),
                null, null, null, null);
    }

    // ==================================================================
    // LECTURE D'UN PORTEFEUILLE
    // ==================================================================

    @Test
    @DisplayName("getById : retourne le portefeuille (propriétaire, solde, devise XOF)")
    void getById_shouldReturnWallet() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet()));

        WalletResponse response = service.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.userId()).isEqualTo(5L);
        assertThat(response.balance()).isEqualByComparingTo("2500");
        assertThat(response.currency()).isEqualTo("XOF");
    }

    @Test
    @DisplayName("getById : lève ResourceNotFoundException si le portefeuille n'existe pas")
    void getById_shouldThrowWhenUnknown() {
        when(walletRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("getByUserId : retrouve le portefeuille à partir de l'id de l'utilisateur")
    void getByUserId_shouldReturnWallet() {
        when(walletRepository.findByUserId(5L)).thenReturn(Optional.of(wallet()));

        WalletResponse response = service.getByUserId(5L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.userId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("getByUserId : lève ResourceNotFoundException si l'utilisateur n'a pas de portefeuille")
    void getByUserId_shouldThrowWhenNoWallet() {
        when(walletRepository.findByUserId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByUserId(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("findAll : convertit la page d'entités en page de DTOs")
    void findAll_shouldMapPage() {
        Pageable pageable = PageRequest.of(0, 10);
        when(walletRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(wallet()), pageable, 1));

        PageResponse<WalletResponse> page = service.findAll(pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(1L);
        assertThat(page.totalElements()).isEqualTo(1);
    }

    // ==================================================================
    // CONSULTATION DU SOLDE
    // ==================================================================

    @Test
    @DisplayName("getBalance : retourne le solde courant et la devise")
    void getBalance_shouldReturnCurrentBalance() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet()));

        WalletBalanceResponse balance = service.getBalance(1L);

        assertThat(balance.walletId()).isEqualTo(1L);
        assertThat(balance.balance()).isEqualByComparingTo("2500");
        assertThat(balance.currency()).isEqualTo("XOF");
    }

    @Test
    @DisplayName("getBalance : lève ResourceNotFoundException si le portefeuille n'existe pas")
    void getBalance_shouldThrowWhenUnknown() {
        when(walletRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBalance(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    // DÉPÔT
    // ==================================================================

    @Test
    @DisplayName("deposit : délègue au TransactionService une transaction de type DEPOSIT")
    void deposit_shouldDelegateAsDepositTransaction() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenReturn(transactionResponse(TransactionType.DEPOSIT));

        TransactionResponse response = service.deposit(1L,
                new WalletOperationRequest(new BigDecimal("1000"), "Dépôt Orange Money"));

        // On capture la requête envoyée au TransactionService pour l'inspecter.
        ArgumentCaptor<TransactionCreateRequest> captor = ArgumentCaptor.forClass(TransactionCreateRequest.class);
        verify(transactionService).create(captor.capture());
        TransactionCreateRequest sent = captor.getValue();

        assertThat(sent.walletId()).isEqualTo(1L); // bon portefeuille
        assertThat(sent.type()).isEqualTo(TransactionType.DEPOSIT); // bon type
        assertThat(sent.amount()).isEqualByComparingTo("1000"); // bon montant
        assertThat(sent.description()).isEqualTo("Dépôt Orange Money");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
    }

    @Test
    @DisplayName("deposit : ne modifie jamais le solde lui-même (pas d'accès au repository)")
    void deposit_shouldNotTouchWalletRepository() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenReturn(transactionResponse(TransactionType.DEPOSIT));

        service.deposit(1L, new WalletOperationRequest(new BigDecimal("1000"), null));

        // Règle d'architecture : seul le TransactionService modifie le solde.
        verifyNoInteractions(walletRepository);
    }

    @Test
    @DisplayName("deposit : propage ResourceNotFoundException si le portefeuille est inconnu")
    void deposit_shouldPropagateNotFound() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

        assertThatThrownBy(() -> service.deposit(99L, new WalletOperationRequest(new BigDecimal("1000"), null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    // RETRAIT
    // ==================================================================

    @Test
    @DisplayName("withdraw : délègue au TransactionService une transaction de type WITHDRAWAL")
    void withdraw_shouldDelegateAsWithdrawalTransaction() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenReturn(transactionResponse(TransactionType.WITHDRAWAL));

        service.withdraw(1L, new WalletOperationRequest(new BigDecimal("700"), null));

        ArgumentCaptor<TransactionCreateRequest> captor = ArgumentCaptor.forClass(TransactionCreateRequest.class);
        verify(transactionService).create(captor.capture());

        assertThat(captor.getValue().walletId()).isEqualTo(1L);
        assertThat(captor.getValue().type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(captor.getValue().amount()).isEqualByComparingTo("700");
        assertThat(captor.getValue().description()).isNull(); // libellé facultatif
    }

    @Test
    @DisplayName("withdraw : propage InsufficientBalanceException quand le solde est insuffisant")
    void withdraw_shouldPropagateInsufficientBalance() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenThrow(new InsufficientBalanceException(new BigDecimal("100"), new BigDecimal("500")));

        assertThatThrownBy(() -> service.withdraw(1L, new WalletOperationRequest(new BigDecimal("500"), null)))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Solde insuffisant");
    }

    @Test
    @DisplayName("withdraw : propage ResourceNotFoundException si le portefeuille est inconnu")
    void withdraw_shouldPropagateNotFound() {
        when(transactionService.create(any(TransactionCreateRequest.class)))
                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

        assertThatThrownBy(() -> service.withdraw(99L, new WalletOperationRequest(new BigDecimal("500"), null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    // HISTORIQUE
    // ==================================================================

    @Test
    @DisplayName("getTransactions : délègue la lecture de l'historique au TransactionService")
    void getTransactions_shouldDelegateToTransactionService() {
        Pageable pageable = PageRequest.of(0, 20);
        PageResponse<TransactionResponse> expected = new PageResponse<>(
                List.of(transactionResponse(TransactionType.DEPOSIT)), 0, 20, 1, 1);
        when(transactionService.findByWallet(1L, pageable)).thenReturn(expected);

        PageResponse<TransactionResponse> result = service.getTransactions(1L, pageable);

        // isSameAs : exactement le même objet, donc aucune transformation
        // intermédiaire.
        assertThat(result).isSameAs(expected);
    }

    @Test
    @DisplayName("getTransactions : propage ResourceNotFoundException si le portefeuille est inconnu")
    void getTransactions_shouldPropagateNotFound() {
        Pageable pageable = PageRequest.of(0, 20);
        when(transactionService.findByWallet(99L, pageable))
                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

        assertThatThrownBy(() -> service.getTransactions(99L, pageable))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
