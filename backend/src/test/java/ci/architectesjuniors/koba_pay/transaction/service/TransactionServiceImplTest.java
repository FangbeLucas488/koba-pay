package ci.architectesjuniors.koba_pay.transaction.service;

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

import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import org.mapstruct.factory.Mappers;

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
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;

/**
 * Unit tests for {@link TransactionServiceImpl}.
 *
 * <h3>Why this class matters the most</h3>
 * It is the ONLY place in the project that changes a wallet balance.
 * A bug here means wrong money. So we test the balance computation in every
 * case (deposit, withdrawal, exact withdrawal, withdrawal above the balance,
 * chained operations), the search filters and the deletion rules.
 *
 * <h3>Tools used</h3>
 * <ul>
 * <li>{@code @Mock}: fake repositories, no real database;</li>
 * <li>{@code ArgumentCaptor}: grabs the object really passed to a mock so we
 * can inspect it;</li>
 * <li>Each test follows Given (setup) / When (action) / Then (assertions).</li>
 * </ul>
 *
 * Run only this class:
 * {@code ./mvnw test -Dtest=TransactionServiceImplTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionServiceImpl")
class TransactionServiceImplTest {

    private static final Long EXISTING_WALLET_ID = 1L;
    private static final Long UNKNOWN_WALLET_ID = 99L;
    private static final Long EXISTING_TRANSACTION_ID = 100L;
    private static final Long UNKNOWN_TRANSACTION_ID = 999L;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletRepository walletRepository;

    private TransactionServiceImpl transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionServiceImpl(
                transactionRepository, walletRepository, Mappers.getMapper(TransactionMapper.class));
    }

    // ------------------------------------------------------------------
    // Helper: builds the wallet (id = 1) with the requested balance (in XOF)
    // ------------------------------------------------------------------
    private WalletEntity buildWalletWithBalance(String balance) {
        UserEntity owner = new UserEntity();
        owner.setId(1L);
        owner.setFirstName("Jean");
        owner.setLastName("Kouassi");

        WalletEntity wallet = new WalletEntity();
        wallet.setId(EXISTING_WALLET_ID);
        wallet.setBalance(new BigDecimal(balance));
        wallet.setUser(owner);
        return wallet;
    }
    // ------------------------------------------------------------------
    // Helper: builds a transaction "as it would be stored in the database"
    // with the requested status
    // ------------------------------------------------------------------
    private TransactionEntity buildTransactionWithStatus(TransactionStatus status) {
        TransactionEntity transaction = new TransactionEntity();
        transaction.setId(EXISTING_TRANSACTION_ID);
        transaction.setWallet(buildWalletWithBalance("1000"));
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setStatus(status);
        transaction.setAmount(new BigDecimal("500"));
        transaction.setBalanceAfter(new BigDecimal("1000"));
        transaction.setDescription("Deposit");
        transaction.setCreatedAt(Instant.now());
        return transaction;
    }

    // ------------------------------------------------------------------
    // Helper: makes save() behave like JPA, i.e. return the received entity
    // with an assigned id (100).
    // ------------------------------------------------------------------
    private void stubSaveToReturnEntityWithGeneratedId() {
        when(transactionRepository.save(any(TransactionEntity.class))).thenAnswer(invocation -> {
            TransactionEntity savedTransaction = invocation.getArgument(0);
            savedTransaction.setId(EXISTING_TRANSACTION_ID);
            return savedTransaction;
        });
    }

    // ==================================================================
    // CREATE: DEPOSIT
    // ==================================================================

    @Test
    @DisplayName("create DEPOSIT: increases the balance and returns the balance after the operation")
    void create_withDeposit_shouldIncreaseWalletBalance() {
        // GIVEN: a wallet holding 1000 XOF
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));
        stubSaveToReturnEntityWithGeneratedId();

        // WHEN: we deposit 500 XOF
        TransactionResponse response = transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.DEPOSIT, new BigDecimal("500"), "Deposit"));

        // THEN: 1000 + 500 = 1500, both on the wallet AND in the response
        assertThat(wallet.getBalance()).isEqualByComparingTo("1500");
        assertThat(response.balanceAfter()).isEqualByComparingTo("1500");
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(response.walletId()).isEqualTo(EXISTING_WALLET_ID);
        assertThat(response.reference()).isNotNull(); // public UUID is generated
    }

    @Test
    @DisplayName("create: saves a SUCCESS transaction attached to the right wallet")
    void create_shouldSaveSuccessfulTransactionLinkedToWallet() {
        // GIVEN
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));
        stubSaveToReturnEntityWithGeneratedId();

        // WHEN
        transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.DEPOSIT, new BigDecimal("500"), "Salary"));

        // THEN: capture the entity really sent to save() and check every field
        ArgumentCaptor<TransactionEntity> transactionCaptor = ArgumentCaptor.forClass(TransactionEntity.class);
        verify(transactionRepository).save(transactionCaptor.capture());
        TransactionEntity savedTransaction = transactionCaptor.getValue();

        assertThat(savedTransaction.getWallet()).isSameAs(wallet);
        assertThat(savedTransaction.getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(savedTransaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(savedTransaction.getAmount()).isEqualByComparingTo("500");
        assertThat(savedTransaction.getBalanceAfter()).isEqualByComparingTo("1500");
        assertThat(savedTransaction.getDescription()).isEqualTo("Salary");
    }

    // ==================================================================
    // CREATE: WITHDRAWAL
    // ==================================================================

    @Test
    @DisplayName("create WITHDRAWAL: decreases the balance")
    void create_withWithdrawal_shouldDecreaseWalletBalance() {
        // GIVEN
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));
        stubSaveToReturnEntityWithGeneratedId();

        // WHEN: we withdraw 400 XOF, without a description
        TransactionResponse response = transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.WITHDRAWAL, new BigDecimal("400"), null));

        // THEN: 1000 - 400 = 600
        assertThat(wallet.getBalance()).isEqualByComparingTo("600");
        assertThat(response.balanceAfter()).isEqualByComparingTo("600");
        assertThat(response.type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(response.description()).isNull(); // the description is optional
    }

    @Test
    @DisplayName("create WITHDRAWAL: allows withdrawing exactly the whole balance (boundary case)")
    void create_withWithdrawalEqualToBalance_shouldEmptyWallet() {
        // GIVEN
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));
        stubSaveToReturnEntityWithGeneratedId();

        // WHEN
        transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.WITHDRAWAL, new BigDecimal("1000"), null));

        // THEN
        assertThat(wallet.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("create WITHDRAWAL: refuses 1 XOF more than the balance (boundary case)")
    void create_withWithdrawalOneXofAboveBalance_shouldThrowInsufficientBalance() {
        // GIVEN
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.WITHDRAWAL, new BigDecimal("1001"), null)))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(wallet.getBalance()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("create WITHDRAWAL: insufficient balance => exception, balance untouched, nothing saved")
    void create_withWithdrawalAboveBalance_shouldThrowAndSaveNothing() {
        // GIVEN: only 100 XOF available
        WalletEntity wallet = buildWalletWithBalance("100");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));

        // WHEN / THEN: trying to withdraw 500 XOF
        assertThatThrownBy(() -> transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.WITHDRAWAL, new BigDecimal("500"), null)))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessageContaining("Solde insuffisant");

        // The balance did not move and no transaction was saved.
        assertThat(wallet.getBalance()).isEqualByComparingTo("100");
        verify(transactionRepository, never()).save(any());
    }

    // ==================================================================
    // CREATE: CHAINING AND ERRORS
    // ==================================================================

    @Test
    @DisplayName("create: a deposit followed by a withdrawal gives the right final balance")
    void create_withDepositThenWithdrawal_shouldComputeCorrectFinalBalance() {
        // GIVEN: the same wallet object is returned on both calls,
        // so the balance evolves from one operation to the next.
        WalletEntity wallet = buildWalletWithBalance("1000");
        when(walletRepository.findById(EXISTING_WALLET_ID)).thenReturn(Optional.of(wallet));
        stubSaveToReturnEntityWithGeneratedId();

        // WHEN
        TransactionResponse depositResponse = transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.DEPOSIT, new BigDecimal("500"), null));
        TransactionResponse withdrawalResponse = transactionService.create(new TransactionCreateRequest(
                EXISTING_WALLET_ID, TransactionType.WITHDRAWAL, new BigDecimal("200"), null));

        // THEN
        assertThat(depositResponse.balanceAfter()).isEqualByComparingTo("1500"); // 1000 + 500
        assertThat(withdrawalResponse.balanceAfter()).isEqualByComparingTo("1300"); // 1500 - 200
        assertThat(wallet.getBalance()).isEqualByComparingTo("1300");
    }

    @Test
    @DisplayName("create: throws ResourceNotFoundException when the wallet does not exist")
    void create_withUnknownWallet_shouldThrowResourceNotFound() {
        // GIVEN
        when(walletRepository.findById(UNKNOWN_WALLET_ID)).thenReturn(Optional.empty());

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.create(new TransactionCreateRequest(
                UNKNOWN_WALLET_ID, TransactionType.DEPOSIT, new BigDecimal("500"), null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(transactionRepository, never()).save(any());
    }

    // ==================================================================
    // READ
    // ==================================================================

    @Test
    @DisplayName("getById: returns the transaction with all its fields")
    void getById_withExistingTransaction_shouldReturnTransaction() {
        // GIVEN
        when(transactionRepository.findById(EXISTING_TRANSACTION_ID))
                .thenReturn(Optional.of(buildTransactionWithStatus(TransactionStatus.SUCCESS)));

        // WHEN
        TransactionResponse response = transactionService.getById(EXISTING_TRANSACTION_ID);

        // THEN
        assertThat(response.id()).isEqualTo(EXISTING_TRANSACTION_ID);
        assertThat(response.walletId()).isEqualTo(EXISTING_WALLET_ID);
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);
    }

    @Test
    @DisplayName("getById: throws ResourceNotFoundException when the transaction does not exist")
    void getById_withUnknownTransaction_shouldThrowResourceNotFound() {
        // GIVEN
        when(transactionRepository.findById(UNKNOWN_TRANSACTION_ID)).thenReturn(Optional.empty());

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.getById(UNKNOWN_TRANSACTION_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("getByReference: finds the transaction by its public UUID")
    void getByReference_withExistingReference_shouldReturnTransaction() {
        // GIVEN
        TransactionEntity transaction = buildTransactionWithStatus(TransactionStatus.SUCCESS);
        when(transactionRepository.findByReference(transaction.getReference()))
                .thenReturn(Optional.of(transaction));

        // WHEN
        TransactionResponse response = transactionService.getByReference(transaction.getReference());

        // THEN
        assertThat(response.reference()).isEqualTo(transaction.getReference());
    }

    @Test
    @DisplayName("getByReference: throws ResourceNotFoundException when the reference is unknown")
    void getByReference_withUnknownReference_shouldThrowResourceNotFound() {
        // GIVEN
        UUID unknownReference = UUID.randomUUID();
        when(transactionRepository.findByReference(unknownReference)).thenReturn(Optional.empty());

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.getByReference(unknownReference))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    // SEARCH (findAll with filters)
    // ==================================================================

    @Test
    @DisplayName("findAll: maps the page of entities to a page of DTOs")
    void findAll_withoutFilters_shouldMapEntityPageToDtoPage() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 10);
        when(transactionRepository.search(null, "", pageable)).thenReturn(
                new PageImpl<>(List.of(buildTransactionWithStatus(TransactionStatus.SUCCESS)), pageable, 1));

        // WHEN
        PageResponse<TransactionResponse> page = transactionService.findAll(null, null, pageable);

        // THEN
        assertThat(page.content()).hasSize(1);
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("findAll: a null search term becomes an empty term (no text filter)")
    void findAll_withNullSearch_shouldUseEmptySearchTerm() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 20);
        when(transactionRepository.search(null, "", pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        // WHEN
        transactionService.findAll(null, null, pageable);

        // THEN
        verify(transactionRepository).search(null, "", pageable);
    }

    @Test
    @DisplayName("findAll: a blank search term becomes an empty term (no text filter)")
    void findAll_withBlankSearch_shouldUseEmptySearchTerm() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 20);
        when(transactionRepository.search(null, "", pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        // WHEN
        transactionService.findAll("    ", null, pageable);

        // THEN
        verify(transactionRepository).search(null, "", pageable);
    }

    @Test
    @DisplayName("findAll: trims, lowercases and wraps the search term with % for a partial match")
    void findAll_withSearchTerm_shouldNormalizeTermForPartialMatch() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 20);
        when(transactionRepository.search(null, "%john%", pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        // WHEN: the raw term has spaces and mixed case
        transactionService.findAll("  JoHn  ", null, pageable);

        // THEN
        verify(transactionRepository).search(null, "%john%", pageable);
    }

    @Test
    @DisplayName("findAll: forwards the type filter to the repository")
    void findAll_withTypeFilter_shouldForwardTypeToRepository() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 20);
        when(transactionRepository.search(TransactionType.WITHDRAWAL, "", pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        // WHEN
        transactionService.findAll(null, TransactionType.WITHDRAWAL, pageable);

        // THEN
        verify(transactionRepository).search(TransactionType.WITHDRAWAL, "", pageable);
    }

    @Test
    @DisplayName("findByWallet: returns the history of an existing wallet")
    void findByWallet_withExistingWallet_shouldReturnHistory() {
        // GIVEN
        Pageable pageable = PageRequest.of(0, 20);
        when(walletRepository.existsById(EXISTING_WALLET_ID)).thenReturn(true);
        when(transactionRepository.findByWalletIdOrderByCreatedAtDesc(EXISTING_WALLET_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(buildTransactionWithStatus(TransactionStatus.SUCCESS)), pageable, 1));

        // WHEN
        PageResponse<TransactionResponse> page = transactionService.findByWallet(EXISTING_WALLET_ID, pageable);

        // THEN
        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).walletId()).isEqualTo(EXISTING_WALLET_ID);
    }

    @Test
    @DisplayName("findByWallet: throws ResourceNotFoundException when the wallet does not exist")
    void findByWallet_withUnknownWallet_shouldThrowResourceNotFound() {
        // GIVEN
        when(walletRepository.existsById(UNKNOWN_WALLET_ID)).thenReturn(false);

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.findByWallet(UNKNOWN_WALLET_ID, PageRequest.of(0, 20)))
                .isInstanceOf(ResourceNotFoundException.class);

        // No need to query the transactions of a wallet that does not exist.
        verify(transactionRepository, never()).findByWalletIdOrderByCreatedAtDesc(any(), any());
    }

    // ==================================================================
    // UPDATE DESCRIPTION
    // ==================================================================

    @Test
    @DisplayName("updateDescription: changes only the description (amount and balance untouched)")
    void updateDescription_withExistingTransaction_shouldChangeOnlyDescription() {
        // GIVEN
        when(transactionRepository.findById(EXISTING_TRANSACTION_ID))
                .thenReturn(Optional.of(buildTransactionWithStatus(TransactionStatus.SUCCESS)));

        // WHEN
        TransactionResponse response = transactionService.updateDescription(
                EXISTING_TRANSACTION_ID, new TransactionUpdateRequest("New description"));

        // THEN
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.amount()).isEqualByComparingTo("500");
        assertThat(response.balanceAfter()).isEqualByComparingTo("1000");
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
    }

    @Test
    @DisplayName("updateDescription: throws ResourceNotFoundException when the transaction does not exist")
    void updateDescription_withUnknownTransaction_shouldThrowResourceNotFound() {
        // GIVEN
        when(transactionRepository.findById(UNKNOWN_TRANSACTION_ID)).thenReturn(Optional.empty());

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.updateDescription(
                UNKNOWN_TRANSACTION_ID, new TransactionUpdateRequest("any description")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    // DELETE
    // ==================================================================

    @Test
    @DisplayName("delete: allows deleting a PENDING transaction")
    void delete_withPendingTransaction_shouldDeleteIt() {
        // GIVEN
        TransactionEntity pendingTransaction = buildTransactionWithStatus(TransactionStatus.PENDING);
        when(transactionRepository.findById(EXISTING_TRANSACTION_ID)).thenReturn(Optional.of(pendingTransaction));

        // WHEN
        transactionService.delete(EXISTING_TRANSACTION_ID);

        // THEN
        verify(transactionRepository).delete(pendingTransaction);
    }

    @Test
    @DisplayName("delete: allows deleting a FAILED transaction")
    void delete_withFailedTransaction_shouldDeleteIt() {
        // GIVEN
        TransactionEntity failedTransaction = buildTransactionWithStatus(TransactionStatus.FAILED);
        when(transactionRepository.findById(EXISTING_TRANSACTION_ID)).thenReturn(Optional.of(failedTransaction));

        // WHEN
        transactionService.delete(EXISTING_TRANSACTION_ID);

        // THEN
        verify(transactionRepository).delete(failedTransaction);
    }

    @Test
    @DisplayName("delete: refuses to delete a SUCCESS transaction (immutable)")
    void delete_withSuccessfulTransaction_shouldThrowBusinessRuleException() {
        // GIVEN
        when(transactionRepository.findById(EXISTING_TRANSACTION_ID))
                .thenReturn(Optional.of(buildTransactionWithStatus(TransactionStatus.SUCCESS)));

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.delete(EXISTING_TRANSACTION_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("immuable");

        verify(transactionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("delete: throws ResourceNotFoundException when the transaction does not exist")
    void delete_withUnknownTransaction_shouldThrowResourceNotFound() {
        // GIVEN
        when(transactionRepository.findById(UNKNOWN_TRANSACTION_ID)).thenReturn(Optional.empty());

        // WHEN / THEN
        assertThatThrownBy(() -> transactionService.delete(UNKNOWN_TRANSACTION_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(transactionRepository, never()).delete(any());
    }
}