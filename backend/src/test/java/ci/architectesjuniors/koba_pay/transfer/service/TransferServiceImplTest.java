package ci.architectesjuniors.koba_pay.transfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.common.util.Identifiers;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.transfer.dto.TransferRequest;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.user.repository.UserRepository;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {

    private static final Long SENDER_USER_ID = 1L;
    private static final Long RECIPIENT_USER_ID = 2L;
    private static final Long SENDER_WALLET_ID = 10L;
    private static final Long RECIPIENT_WALLET_ID = 20L;
    private static final Long SENDER_TRANSACTION_ID = 100L;
    private static final Long RECIPIENT_TRANSACTION_ID = 200L;

    private static final String RECIPIENT_PHONE_INPUT = "0702222222";
    private static final BigDecimal AMOUNT = new BigDecimal("5000");
    private static final String DESCRIPTION = "Rent for October";

    @Mock
    private UserRepository userRepository;
    @Mock
    private WalletRepository walletRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private TransactionService transactionService;
    @Mock
    private TransactionMapper mapper;

    @Captor
    private ArgumentCaptor<Collection<Long>> lockedUserIdsCaptor;

    @InjectMocks
    private TransferServiceImpl transferService;

    private UserEntity senderUser;
    private UserEntity recipientUser;
    private WalletEntity senderWallet;
    private WalletEntity recipientWallet;
    private TransactionEntity senderLeg;
    private TransactionEntity recipientLeg;
    private TransferRequest request;

    // Requests the service is expected to send to the transaction service, one per leg.
    private TransactionCreateRequest expectedWithdrawal;
    private TransactionCreateRequest expectedDeposit;

    @BeforeEach
    void setUp() {
        senderUser = buildUser(SENDER_USER_ID, "Koné", "Awa", "+2250701111111");
        recipientUser = buildUser(RECIPIENT_USER_ID, "Traoré", "Moussa", "+2250702222222");
        senderWallet = buildWallet(SENDER_WALLET_ID, senderUser);
        recipientWallet = buildWallet(RECIPIENT_WALLET_ID, recipientUser);

        // The two persisted legs, as the transaction service would have saved them (not linked yet).
        senderLeg = buildTransactionEntity(SENDER_TRANSACTION_ID, senderWallet, TransactionType.WITHDRAWAL);
        recipientLeg = buildTransactionEntity(RECIPIENT_TRANSACTION_ID, recipientWallet, TransactionType.DEPOSIT);

        request = new TransferRequest(RECIPIENT_PHONE_INPUT, AMOUNT, DESCRIPTION);
        expectedWithdrawal = new TransactionCreateRequest(
                SENDER_WALLET_ID, TransactionType.WITHDRAWAL, AMOUNT, DESCRIPTION);
        expectedDeposit = new TransactionCreateRequest(
                RECIPIENT_WALLET_ID, TransactionType.DEPOSIT, AMOUNT, DESCRIPTION);
    }

    // -------------------------------------------------------------------------
    // Test data builders
    // -------------------------------------------------------------------------

    private static UserEntity buildUser(Long id, String lastName, String firstName, String phoneNumber) {
        return UserEntity.builder().id(id).lastName(lastName).firstName(firstName).phoneNumber(phoneNumber).build();
    }

    private static WalletEntity buildWallet(Long id, UserEntity owner) {
        WalletEntity wallet = new WalletEntity();
        wallet.setId(id);
        wallet.setUser(owner);
        return wallet;
    }

    private static TransactionEntity buildTransactionEntity(Long id, WalletEntity wallet, TransactionType type) {
        TransactionEntity transaction = new TransactionEntity();
        transaction.setId(id);
        transaction.setWallet(wallet);
        transaction.setType(type);
        transaction.setAmount(AMOUNT);
        return transaction;
    }

    private static TransactionResponse buildResponse(Long id, Long walletId, TransactionType type) {
        return new TransactionResponse(id, UUID.randomUUID(), walletId, type, TransactionStatus.SUCCESS,
                AMOUNT, BigDecimal.ZERO, DESCRIPTION, Instant.now(),
                null,   // transferReference
                null,   // counterparty
                null,   // reversedAt
                null);  // reversalOfTransferReference
    }

    // -------------------------------------------------------------------------
    // Stubbing helpers (kept separate so each test only stubs what it really uses)
    // -------------------------------------------------------------------------

    private void stubRecipientLookup() {
        when(userRepository.findByPhoneNumber(Identifiers.normalizePhone(RECIPIENT_PHONE_INPUT)))
                .thenReturn(Optional.of(recipientUser));
    }

    private void stubWalletLocking() {
        when(walletRepository.findAllByUserIdInForUpdate(any()))
                .thenReturn(List.of(senderWallet, recipientWallet));
    }

    private void stubWithdrawal() {
        when(transactionService.create(expectedWithdrawal))
                .thenReturn(buildResponse(SENDER_TRANSACTION_ID, SENDER_WALLET_ID, TransactionType.WITHDRAWAL));
    }

    private void stubDeposit() {
        when(transactionService.create(expectedDeposit))
                .thenReturn(buildResponse(RECIPIENT_TRANSACTION_ID, RECIPIENT_WALLET_ID, TransactionType.DEPOSIT));
    }

    private void stubPersistedLegs() {
        when(transactionRepository.findById(SENDER_TRANSACTION_ID)).thenReturn(Optional.of(senderLeg));
        when(transactionRepository.findById(RECIPIENT_TRANSACTION_ID)).thenReturn(Optional.of(recipientLeg));
    }

    /** Stubs everything a successful transfer needs and returns the response the mapper will produce. */
    private TransactionResponse stubSuccessfulTransfer() {
        stubRecipientLookup();
        stubWalletLocking();
        stubWithdrawal();
        stubDeposit();
        stubPersistedLegs();
        TransactionResponse mapped = buildResponse(SENDER_TRANSACTION_ID, SENDER_WALLET_ID, TransactionType.WITHDRAWAL);
        when(mapper.toResponse(senderLeg)).thenReturn(mapped);
        return mapped;
    }

    // -------------------------------------------------------------------------
    // Successful transfer
    // -------------------------------------------------------------------------

    @Test
    void transfer_debitsTheSenderThenCreditsTheRecipient() {
        stubSuccessfulTransfer();

        transferService.transfer(SENDER_USER_ID, request);

        // The sender is debited first, so an insufficient balance fails before anything is credited.
        InOrder inOrder = inOrder(transactionService);
        inOrder.verify(transactionService).create(expectedWithdrawal);
        inOrder.verify(transactionService).create(expectedDeposit);
    }

    @Test
    void transfer_returnsTheSenderSideTransaction() {
        TransactionResponse expected = stubSuccessfulTransfer();

        TransactionResponse actual = transferService.transfer(SENDER_USER_ID, request);

        assertThat(actual).isSameAs(expected);
        verify(mapper).toResponse(senderLeg);
    }

    @Test
    void transfer_linksBothLegsWithTheSameTransferReference() {
        stubSuccessfulTransfer();

        transferService.transfer(SENDER_USER_ID, request);

        assertThat(senderLeg.getTransferReference()).isNotNull();
        assertThat(recipientLeg.getTransferReference()).isEqualTo(senderLeg.getTransferReference());
    }

    @Test
    void transfer_pointsEachLegToTheWalletOnTheOtherSide() {
        stubSuccessfulTransfer();

        transferService.transfer(SENDER_USER_ID, request);

        // The sender sees who received the money, the recipient sees who sent it.
        assertThat(senderLeg.getCounterpartyWallet()).isSameAs(recipientWallet);
        assertThat(recipientLeg.getCounterpartyWallet()).isSameAs(senderWallet);
    }

    @Test
    void transfer_generatesANewTransferReferenceForEachTransfer() {
        stubSuccessfulTransfer();
        transferService.transfer(SENDER_USER_ID, request);
        UUID firstReference = senderLeg.getTransferReference();

        // Same transfer repeated: the legs are reset to simulate two fresh persisted transactions.
        senderLeg.setTransferReference(null);
        recipientLeg.setTransferReference(null);
        transferService.transfer(SENDER_USER_ID, request);

        assertThat(senderLeg.getTransferReference()).isNotEqualTo(firstReference);
    }

    @Test
    void transfer_acceptsAMissingDescription() {
        TransferRequest withoutDescription = new TransferRequest(RECIPIENT_PHONE_INPUT, AMOUNT, null);
        TransactionCreateRequest withdrawalWithoutDescription =
                new TransactionCreateRequest(SENDER_WALLET_ID, TransactionType.WITHDRAWAL, AMOUNT, null);
        TransactionCreateRequest depositWithoutDescription =
                new TransactionCreateRequest(RECIPIENT_WALLET_ID, TransactionType.DEPOSIT, AMOUNT, null);
        stubRecipientLookup();
        stubWalletLocking();
        stubPersistedLegs();
        when(transactionService.create(withdrawalWithoutDescription))
                .thenReturn(buildResponse(SENDER_TRANSACTION_ID, SENDER_WALLET_ID, TransactionType.WITHDRAWAL));
        when(transactionService.create(depositWithoutDescription))
                .thenReturn(buildResponse(RECIPIENT_TRANSACTION_ID, RECIPIENT_WALLET_ID, TransactionType.DEPOSIT));

        transferService.transfer(SENDER_USER_ID, withoutDescription);

        verify(transactionService).create(withdrawalWithoutDescription);
        verify(transactionService).create(depositWithoutDescription);
    }

    // -------------------------------------------------------------------------
    // Recipient lookup
    // -------------------------------------------------------------------------

    @Test
    void transfer_normalizesTheRecipientPhoneNumberBeforeLookingItUp() {
        stubSuccessfulTransfer();

        transferService.transfer(SENDER_USER_ID, request);

        // The lookup uses the normalized number, not the raw text typed by the sender.
        verify(userRepository).findByPhoneNumber(Identifiers.normalizePhone(RECIPIENT_PHONE_INPUT));
    }

    @Test
    void transfer_rejectsAnUnknownRecipient() {
        when(userRepository.findByPhoneNumber(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(BusinessRuleException.class);

        // Nothing is locked, debited or credited.
        verifyNoInteractions(walletRepository, transactionService, transactionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // Self transfer
    // -------------------------------------------------------------------------

    @Test
    void transfer_rejectsATransferToOneself() {
        // The phone number typed by the sender belongs to the sender.
        when(userRepository.findByPhoneNumber(any())).thenReturn(Optional.of(senderUser));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(BusinessRuleException.class);

        verifyNoInteractions(walletRepository, transactionService, transactionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // Wallet locking
    // -------------------------------------------------------------------------

    @Test
    void transfer_locksTheWalletsOfBothUsersInASingleQuery() {
        stubSuccessfulTransfer();

        transferService.transfer(SENDER_USER_ID, request);

        verify(walletRepository).findAllByUserIdInForUpdate(lockedUserIdsCaptor.capture());
        assertThat(lockedUserIdsCaptor.getValue()).containsExactlyInAnyOrder(SENDER_USER_ID, RECIPIENT_USER_ID);
    }

    @Test
    void transfer_doesNotDependOnTheOrderOfTheLockedWallets() {
        stubRecipientLookup();
        // The recipient wallet comes first: the service must match wallets by owner, not by position.
        when(walletRepository.findAllByUserIdInForUpdate(any()))
                .thenReturn(List.of(recipientWallet, senderWallet));
        stubWithdrawal();
        stubDeposit();
        stubPersistedLegs();
        when(mapper.toResponse(senderLeg))
                .thenReturn(buildResponse(SENDER_TRANSACTION_ID, SENDER_WALLET_ID, TransactionType.WITHDRAWAL));

        transferService.transfer(SENDER_USER_ID, request);

        verify(transactionService).create(expectedWithdrawal);
        verify(transactionService).create(expectedDeposit);
    }

    @Test
    void transfer_failsWhenTheSenderHasNoWallet() {
        stubRecipientLookup();
        when(walletRepository.findAllByUserIdInForUpdate(any())).thenReturn(List.of(recipientWallet));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(transactionService, transactionRepository, mapper);
    }

    @Test
    void transfer_failsWhenTheRecipientHasNoWallet() {
        stubRecipientLookup();
        when(walletRepository.findAllByUserIdInForUpdate(any())).thenReturn(List.of(senderWallet));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(transactionService, transactionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // Failures while recording the legs
    // -------------------------------------------------------------------------

    @Test
    void transfer_neverCreditsTheRecipientWhenTheDebitFails() {
        stubRecipientLookup();
        stubWalletLocking();
        // For example an insufficient balance: the transaction service refuses the withdrawal.
        when(transactionService.create(expectedWithdrawal))
                .thenThrow(new BusinessRuleException("Withdrawal refused"));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Withdrawal refused");

        verify(transactionService, never()).create(expectedDeposit);
        verifyNoInteractions(transactionRepository, mapper);
    }

    @Test
    void transfer_propagatesTheFailureOfTheCredit() {
        stubRecipientLookup();
        stubWalletLocking();
        stubWithdrawal();
        // The error must reach the caller so the surrounding database transaction rolls the debit back.
        when(transactionService.create(expectedDeposit))
                .thenThrow(new IllegalStateException("Credit failed"));

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Credit failed");

        // The legs are never linked or returned after a failure.
        verifyNoInteractions(transactionRepository, mapper);
    }

    @Test
    void transfer_failsWhenAPersistedLegCannotBeFound() {
        stubRecipientLookup();
        stubWalletLocking();
        stubWithdrawal();
        stubDeposit();
        when(transactionRepository.findById(SENDER_TRANSACTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(SENDER_USER_ID, request))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(mapper);
    }
}
