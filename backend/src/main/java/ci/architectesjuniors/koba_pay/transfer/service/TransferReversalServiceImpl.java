package ci.architectesjuniors.koba_pay.transfer.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransferReversalServiceImpl implements TransferReversalService {

    private static final String TRANSFER_RESOURCE = "Transfert";
    private static final String ALREADY_REVERSED = "Ce transfert a déjà été annulé";
    private static final String REVERSAL_CANNOT_BE_REVERSED = "Une annulation de transfert ne peut pas être annulée";
    private static final String NOT_LAST_TRANSACTION = "Seule la dernière transaction de l'expéditeur peut être annulée";
    private static final String REVERSAL_DESCRIPTION = "Annulation de transfert";

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;
    private final TransactionMapper mapper;

    /** The two legs of the transfer being cancelled. */
    private record TransferLegs(TransactionEntity debit, TransactionEntity credit) {

        WalletEntity senderWallet() {
            return debit.getWallet();
        }

        WalletEntity recipientWallet() {
            return credit.getWallet();
        }
    }

    @Override
    @Transactional
    public TransactionResponse reverse(UUID transferReference) {
        TransferLegs originalLegs = lockWalletsAndLoadLegs(transferReference);
        assertReversible(originalLegs);
        TransactionEntity senderRefundLeg = moveMoneyBack(originalLegs, transferReference);
        markAsReversed(originalLegs);
        return mapper.toResponse(senderRefundLeg);
    }

    /**
     * Locks both wallets BEFORE reading any transaction. Only ids are read first, so no stale
     * entity (balance, reversedAt) lands in the persistence context. Once the locks are held,
     * the checks that follow are race-free: two admins clicking "reverse" at the same time
     * cannot both succeed.
     */
    private TransferLegs lockWalletsAndLoadLegs(UUID transferReference) {
        List<Long> walletIds = transactionRepository.findWalletIdsByTransferReference(transferReference);
        if (walletIds.isEmpty()) {
            throw new ResourceNotFoundException(TRANSFER_RESOURCE, transferReference);
        }
        walletRepository.findAllByIdInForUpdate(walletIds);

        List<TransactionEntity> legs = transactionRepository.findAllByTransferReference(transferReference);
        return new TransferLegs(
                pickLeg(legs, TransactionType.WITHDRAWAL, transferReference),
                pickLeg(legs, TransactionType.DEPOSIT, transferReference));
    }

    /** Business rules: a reversal cannot be reversed, a transfer is reversed once, and only if it is the last one. */
    private void assertReversible(TransferLegs originalLegs) {
        TransactionEntity debitLeg = originalLegs.debit();
        if (debitLeg.getReversalOfTransferReference() != null) {
            throw new BusinessRuleException(REVERSAL_CANNOT_BE_REVERSED);
        }
        if (debitLeg.getReversedAt() != null) {
            throw new BusinessRuleException(ALREADY_REVERSED);
        }
        Long senderWalletId = originalLegs.senderWallet().getId();
        TransactionEntity senderLastTransaction = transactionRepository
                .findFirstByWalletIdOrderByCreatedAtDescIdDesc(senderWalletId)
                .orElseThrow(() -> new IllegalStateException(
                        "Sender wallet %d has no transaction".formatted(senderWalletId)));
        if (!senderLastTransaction.getId().equals(debitLeg.getId())) {
            throw new BusinessRuleException(NOT_LAST_TRANSACTION);
        }
    }

    /**
     * Debits the recipient, credits the sender, and links the two new legs together and to the
     * transfer they cancel. The transaction service owns the balance rules: if the recipient
     * already spent the money, an InsufficientBalanceException (422) rolls everything back.
     *
     * @return the new leg seen by the sender (the refund)
     */
    private TransactionEntity moveMoneyBack(TransferLegs originalLegs, UUID originalTransferReference) {
        WalletEntity senderWallet = originalLegs.senderWallet();
        WalletEntity recipientWallet = originalLegs.recipientWallet();
        BigDecimal amount = originalLegs.debit().getAmount();

        TransactionResponse recipientDebit = transactionService.create(new TransactionCreateRequest(
                recipientWallet.getId(), TransactionType.WITHDRAWAL, amount, REVERSAL_DESCRIPTION));
        TransactionResponse senderRefund = transactionService.create(new TransactionCreateRequest(
                senderWallet.getId(), TransactionType.DEPOSIT, amount, REVERSAL_DESCRIPTION));

        UUID reversalReference = UUID.randomUUID();
        TransactionEntity senderRefundLeg = linkReversalLeg(
                senderRefund.id(), recipientWallet, reversalReference, originalTransferReference);
        linkReversalLeg(recipientDebit.id(), senderWallet, reversalReference, originalTransferReference);
        return senderRefundLeg;
    }

    /** Flags the original legs so the transfer can never be reversed twice. */
    private void markAsReversed(TransferLegs originalLegs) {
        Instant reversedAt = Instant.now();
        originalLegs.debit().setReversedAt(reversedAt);
        originalLegs.credit().setReversedAt(reversedAt);
    }

    private TransactionEntity pickLeg(List<TransactionEntity> legs, TransactionType type, UUID transferReference) {
        return legs.stream()
                .filter(leg -> leg.getType() == type)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Transfer %s has no %s leg".formatted(transferReference, type)));
    }

    /** Marks an already persisted transaction as one leg of a reversal. */
    private TransactionEntity linkReversalLeg(Long transactionId, WalletEntity counterpartyWallet,
                                              UUID reversalReference, UUID originalTransferReference) {
        TransactionEntity leg = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "Transaction %d vanished during the reversal".formatted(transactionId)));
        leg.setCounterpartyWallet(counterpartyWallet);
        leg.setTransferReference(reversalReference);
        leg.setReversalOfTransferReference(originalTransferReference);
        return leg;
    }
}