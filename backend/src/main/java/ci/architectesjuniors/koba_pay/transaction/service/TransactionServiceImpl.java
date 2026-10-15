package ci.architectesjuniors.koba_pay.transaction.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionEntity;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.mapper.TransactionMapper;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private static final String RESOURCE = "Transaction";

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final TransactionMapper mapper;

    @Override
    @Transactional
    public TransactionResponse create(TransactionCreateRequest request) {
        WalletEntity wallet = walletRepository.findById(request.walletId())
                .orElseThrow(() -> new ResourceNotFoundException("Portefeuille", request.walletId()));

        BigDecimal newBalance = switch (request.type()) {
            case DEPOSIT -> wallet.getBalance().add(request.amount());
            case WITHDRAWAL -> {
                if (wallet.getBalance().compareTo(request.amount()) < 0) {
                    throw new InsufficientBalanceException(wallet.getBalance(), request.amount());
                }
                yield wallet.getBalance().subtract(request.amount());
            }
        };
        wallet.setBalance(newBalance);

        TransactionEntity tx = new TransactionEntity();
        tx.setWallet(wallet);
        tx.setType(request.type());
        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setAmount(request.amount());
        tx.setBalanceAfter(newBalance);
        tx.setDescription(request.description());

        return mapper.toResponse(transactionRepository.save(tx));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getByReference(UUID reference) {
        return transactionRepository.findByReference(reference)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE + " (référence)", reference));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> findAll(String search, TransactionType type, Pageable pageable) {
        String s = search == null ? "" : search.trim();
        String term = s.isEmpty() ? "" : "%" + s.toLowerCase(Locale.ROOT) + "%";
        return PageResponse.from(transactionRepository.search(type, term, pageable).map(mapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> findByWallet(Long walletId, Pageable pageable) {
        if (!walletRepository.existsById(walletId)) {
            throw new ResourceNotFoundException("Portefeuille", walletId);
        }
        return PageResponse.from(
                transactionRepository.findByWalletIdOrderByCreatedAtDesc(walletId, pageable).map(mapper::toResponse));
    }

    @Override
    @Transactional
    public TransactionResponse updateDescription(Long id, TransactionUpdateRequest request) {
        TransactionEntity tx = findOrThrow(id);
        tx.setDescription(request.description());
        return mapper.toResponse(tx);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        TransactionEntity tx = findOrThrow(id);
        if (tx.getStatus() == TransactionStatus.SUCCESS) {
            throw new BusinessRuleException(
                    "Une transaction aboutie (SUCCESS) est immuable et ne peut pas être supprimée");
        }
        transactionRepository.delete(tx);
    }

    private TransactionEntity findOrThrow(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
