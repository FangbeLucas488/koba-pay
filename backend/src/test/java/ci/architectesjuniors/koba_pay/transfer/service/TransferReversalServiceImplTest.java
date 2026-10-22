package ci.architectesjuniors.koba_pay.transfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransferReversalServiceImpl")
class TransferReversalServiceImplTest {

    private static final long SENDER_WALLET_ID = 10L;
    private static final long RECIPIENT_WALLET_ID = 20L;
    private static final long DEBIT_LEG_ID = 1L;
    private static final long CREDIT_LEG_ID = 2L;
    private static final long RECIPIENT_DEBIT_LEG_ID = 201L;
    private static final long SENDER_REFUND_LEG_ID = 202L;
    private static final BigDecimal AMOUNT = new BigDecimal("5000");
    private static final UUID TRANSFER_REFERENCE = UUID.randomUUID();

    @Mock
    private WalletRepository walletRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private TransactionService transactionService;
    @Mock
    private TransactionMapper mapper;

    @InjectMocks
    private TransferReversalServiceImpl reversalService;

    private final WalletEntity senderWallet = wallet(SENDER_WALLET_ID);
    private final WalletEntity recipientWallet = wallet(RECIPIENT_WALLET_ID);

    private TransactionEntity recipientDebitLeg;
    private TransactionEntity senderRefundLeg;

    // -------------------------------------------------------------------------
    // Rules that reject the reversal
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("throws ResourceNotFoundException when the transfer reference is unknown")
    void reverse_unknownTransfer_throwsNotFound() {
        when(transactionRepository.findWalletIdsByTransferReference(TRANSFER_REFERENCE)).thenReturn(List.of());

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(transactionService, never()).create(any());
    }

    @Test
    @DisplayName("rejects a transfer that has already been reversed")
    void reverse_alreadyReversed_throwsBusinessRule() {
        givenTransfer(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, Instant.now(), null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, Instant.now(), null));

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("déjà été annulé");

        verify(transactionService, never()).create(any());
    }

    @Test
    @DisplayName("rejects the reversal of a reversal")
    void reverse_reversalOfAReversal_throwsBusinessRule() {
        UUID cancelledTransferReference = UUID.randomUUID();
        givenTransfer(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, recipientWallet, null, cancelledTransferReference),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, senderWallet, null, cancelledTransferReference));

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ne peut pas être annulée");

        verify(transactionService, never()).create(any());
    }

    @Test
    @DisplayName("rejects a transfer that is not the sender's last transaction")
    void reverse_notSenderLastTransaction_throwsBusinessRule() {
        givenTransfer(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null));
        TransactionEntity newerTransaction = leg(99L, TransactionType.DEPOSIT, senderWallet, null, null);
        when(transactionRepository.findFirstByWalletIdOrderByCreatedAtDescIdDesc(SENDER_WALLET_ID))
                .thenReturn(Optional.of(newerTransaction));

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("dernière transaction");

        verify(transactionService, never()).create(any());
    }

    @Test
    @DisplayName("propagates the insufficient balance error when the recipient already spent the money")
    void reverse_recipientBalanceTooLow_propagatesAndChangesNothing() {
        TransactionEntity debitLeg = leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null);
        TransactionEntity creditLeg = leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null);
        givenTransfer(debitLeg, creditLeg);
        when(transactionRepository.findFirstByWalletIdOrderByCreatedAtDescIdDesc(SENDER_WALLET_ID))
                .thenReturn(Optional.of(debitLeg));
        when(transactionService.create(any()))
                .thenThrow(new InsufficientBalanceException(BigDecimal.ZERO, AMOUNT));

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(InsufficientBalanceException.class);

        // Only the recipient debit was attempted: the sender was never refunded.
        verify(transactionService, times(1)).create(any());
        verify(transactionRepository, never()).findById(anyLong());
        assertThat(debitLeg.getReversedAt()).isNull();
        assertThat(creditLeg.getReversedAt()).isNull();
    }

    // -------------------------------------------------------------------------
    // Concurrency
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("locks both wallets BEFORE loading the transactions, so the checks are race-free")
    void reverse_locksWalletsBeforeLoadingTransactions() {
        givenTransfer(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, Instant.now(), null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, Instant.now(), null));

        assertThatThrownBy(() -> reversalService.reverse(TRANSFER_REFERENCE))
                .isInstanceOf(BusinessRuleException.class);

        InOrder order = inOrder(walletRepository, transactionRepository);
        order.verify(walletRepository).findAllByIdInForUpdate(List.of(SENDER_WALLET_ID, RECIPIENT_WALLET_ID));
        order.verify(transactionRepository).findAllByTransferReference(TRANSFER_REFERENCE);
    }

    // -------------------------------------------------------------------------
    // Happy path
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("takes the money back from the recipient and refunds the sender")
    void reverse_movesMoneyBack() {
        givenSuccessfulReversal(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null));

        reversalService.reverse(TRANSFER_REFERENCE);

        ArgumentCaptor<TransactionCreateRequest> requests = ArgumentCaptor.forClass(TransactionCreateRequest.class);
        verify(transactionService, times(2)).create(requests.capture());
        TransactionCreateRequest recipientDebit = requests.getAllValues().get(0);
        TransactionCreateRequest senderRefund = requests.getAllValues().get(1);

        assertThat(recipientDebit.walletId()).isEqualTo(RECIPIENT_WALLET_ID);
        assertThat(recipientDebit.type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(recipientDebit.amount()).isEqualByComparingTo(AMOUNT);

        assertThat(senderRefund.walletId()).isEqualTo(SENDER_WALLET_ID);
        assertThat(senderRefund.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(senderRefund.amount()).isEqualByComparingTo(AMOUNT);
    }

    @Test
    @DisplayName("flags both original legs as reversed so the transfer cannot be reversed twice")
    void reverse_flagsOriginalLegs() {
        TransactionEntity debitLeg = leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null);
        TransactionEntity creditLeg = leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null);
        givenSuccessfulReversal(debitLeg, creditLeg);

        reversalService.reverse(TRANSFER_REFERENCE);

        assertThat(debitLeg.getReversedAt()).isNotNull();
        assertThat(creditLeg.getReversedAt()).isEqualTo(debitLeg.getReversedAt());
    }

    @Test
    @DisplayName("links the two new legs together and to the transfer they cancel")
    void reverse_linksNewLegs() {
        givenSuccessfulReversal(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null));

        reversalService.reverse(TRANSFER_REFERENCE);

        assertThat(senderRefundLeg.getReversalOfTransferReference()).isEqualTo(TRANSFER_REFERENCE);
        assertThat(recipientDebitLeg.getReversalOfTransferReference()).isEqualTo(TRANSFER_REFERENCE);
        // Both new legs share one fresh reference, different from the original transfer.
        assertThat(senderRefundLeg.getTransferReference())
                .isNotNull()
                .isEqualTo(recipientDebitLeg.getTransferReference())
                .isNotEqualTo(TRANSFER_REFERENCE);
        // Each side sees the other party as counterparty.
        assertThat(senderRefundLeg.getCounterpartyWallet()).isSameAs(recipientWallet);
        assertThat(recipientDebitLeg.getCounterpartyWallet()).isSameAs(senderWallet);
    }

    @Test
    @DisplayName("returns the sender-side refund transaction")
    void reverse_returnsSenderRefund() {
        givenSuccessfulReversal(
                leg(DEBIT_LEG_ID, TransactionType.WITHDRAWAL, senderWallet, null, null),
                leg(CREDIT_LEG_ID, TransactionType.DEPOSIT, recipientWallet, null, null));

        TransactionResponse result = reversalService.reverse(TRANSFER_REFERENCE);

        assertThat(result.id()).isEqualTo(SENDER_REFUND_LEG_ID);
        assertThat(result.type()).isEqualTo(TransactionType.DEPOSIT);
    }

    // -------------------------------------------------------------------------
    // Test data helpers
    // -------------------------------------------------------------------------

    /** Stubs the lookups common to every scenario: wallet ids and the two legs of the transfer. */
    private void givenTransfer(TransactionEntity debitLeg, TransactionEntity creditLeg) {
        when(transactionRepository.findWalletIdsByTransferReference(TRANSFER_REFERENCE))
                .thenReturn(List.of(SENDER_WALLET_ID, RECIPIENT_WALLET_ID));
        when(transactionRepository.findAllByTransferReference(TRANSFER_REFERENCE))
                .thenReturn(List.of(debitLeg, creditLeg));
    }

    /** Stubs everything needed for a reversal that succeeds from start to finish. */
    private void givenSuccessfulReversal(TransactionEntity debitLeg, TransactionEntity creditLeg) {
        givenTransfer(debitLeg, creditLeg);
        when(transactionRepository.findFirstByWalletIdOrderByCreatedAtDescIdDesc(SENDER_WALLET_ID))
                .thenReturn(Optional.of(debitLeg));

        TransactionResponse recipientDebitResponse = response(RECIPIENT_DEBIT_LEG_ID, TransactionType.WITHDRAWAL);
        TransactionResponse senderRefundResponse = response(SENDER_REFUND_LEG_ID, TransactionType.DEPOSIT);
        when(transactionService.create(any())).thenReturn(recipientDebitResponse, senderRefundResponse);

        recipientDebitLeg = newLeg(RECIPIENT_DEBIT_LEG_ID, TransactionType.WITHDRAWAL, recipientWallet);
        senderRefundLeg = newLeg(SENDER_REFUND_LEG_ID, TransactionType.DEPOSIT, senderWallet);
        when(transactionRepository.findById(RECIPIENT_DEBIT_LEG_ID)).thenReturn(Optional.of(recipientDebitLeg));
        when(transactionRepository.findById(SENDER_REFUND_LEG_ID)).thenReturn(Optional.of(senderRefundLeg));
        when(mapper.toResponse(senderRefundLeg)).thenReturn(senderRefundResponse);
    }

    private static WalletEntity wallet(long id) {
        WalletEntity wallet = new WalletEntity();
        ReflectionTestUtils.setField(wallet, "id", id);
        return wallet;
    }

    /** A leg just persisted by the transaction service: not linked to any transfer yet. */
    private static TransactionEntity newLeg(long id, TransactionType type, WalletEntity wallet) {
        TransactionEntity leg = new TransactionEntity();
        ReflectionTestUtils.setField(leg, "id", id);
        leg.setWallet(wallet);
        leg.setType(type);
        leg.setAmount(AMOUNT);
        return leg;
    }

    /** One leg of the original transfer, already linked by its transfer reference. */
    private static TransactionEntity leg(long id, TransactionType type, WalletEntity wallet, Instant reversedAt,
                                         UUID reversalOfTransferReference) {
        TransactionEntity leg = newLeg(id, type, wallet);
        leg.setTransferReference(TRANSFER_REFERENCE);
        leg.setReversedAt(reversedAt);
        leg.setReversalOfTransferReference(reversalOfTransferReference);
        return leg;
    }

    private static TransactionResponse response(long id, TransactionType type) {
        return new TransactionResponse(id, UUID.randomUUID(), 1L, type, TransactionStatus.SUCCESS, AMOUNT,
                new BigDecimal("45000"), "Annulation de transfert", Instant.now(), null, null, null, null);
    }
}