package ci.architectesjuniors.koba_pay.transfer.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.common.util.Identifiers;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.transfer.dto.TransferRequest;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.user.repository.UserRepository;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private static final String WALLET_RESOURCE = "Portefeuille de l'utilisateur";
    private static final String UNKNOWN_RECIPIENT = "Aucun compte KobaPay ne correspond à ce numéro";
    private static final String SELF_TRANSFER = "Vous ne pouvez pas vous envoyer de l'argent à vous-même";

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;
    private final TransactionMapper mapper;

    @Override
    @Transactional
    public TransactionResponse transfer(Long senderUserId, TransferRequest request) {
        UserEntity recipient = findRecipient(request.recipientPhoneNumber());
        Long recipientUserId = recipient.getId();
        if (recipientUserId.equals(senderUserId)) {
            throw new BusinessRuleException(SELF_TRANSFER);
        }

        // Both wallets are locked in one query ordered by wallet id. Always locking in
        // the same order
        // prevents a deadlock when A -> B and B -> A are submitted at the same time.
        List<WalletEntity> lockedWallets = walletRepository
                .findAllByUserIdInForUpdate(List.of(senderUserId, recipientUserId));
        WalletEntity senderWallet = pickWalletOf(senderUserId, lockedWallets);
        WalletEntity recipientWallet = pickWalletOf(recipientUserId, lockedWallets);

        // The transaction service owns the balance rules (insufficient funds,
        // concurrent updates...),
        // so a transfer cannot bypass them. Any failure rolls back both legs.
        TransactionResponse debit = transactionService.create(new TransactionCreateRequest(
                senderWallet.getId(), TransactionType.WITHDRAWAL, request.amount(), request.description()));
        TransactionResponse credit = transactionService.create(new TransactionCreateRequest(
                recipientWallet.getId(), TransactionType.DEPOSIT, request.amount(), request.description()));

        // Link the two legs to each other so each user can see who is on the other
        // side.
        UUID transferReference = UUID.randomUUID();
        TransactionEntity senderLeg = link(debit.id(), recipientWallet, transferReference);
        link(credit.id(), senderWallet, transferReference);

        return mapper.toResponse(senderLeg);
    }

    /**
     * Resolves the recipient from a phone number written in any accepted format.
     */
    private UserEntity findRecipient(String rawPhoneNumber) {
        String phoneNumber = Identifiers.normalizePhone(rawPhoneNumber);
        return userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new BusinessRuleException(UNKNOWN_RECIPIENT));
    }

    /**
     * Finds the wallet of a given user among the locked wallets, whatever their
     * order.
     */
    private WalletEntity pickWalletOf(Long userId, List<WalletEntity> wallets) {
        return wallets.stream()
                .filter(wallet -> wallet.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(WALLET_RESOURCE, userId));
    }

    /** Marks an already persisted transaction as one leg of a transfer. */
    private TransactionEntity link(Long transactionId, WalletEntity counterpartyWallet, UUID transferReference) {
        TransactionEntity transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "Transaction %d vanished during the transfer".formatted(transactionId)));
        transaction.setCounterpartyWallet(counterpartyWallet);
        transaction.setTransferReference(transferReference);
        return transaction;
    }
}
