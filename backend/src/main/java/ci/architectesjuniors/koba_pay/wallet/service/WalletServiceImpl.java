package ci.architectesjuniors.koba_pay.wallet.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import ci.architectesjuniors.koba_pay.wallet.mapper.WalletMapper;
import ci.architectesjuniors.koba_pay.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WalletServiceImpl implements WalletService {

    private static final String RESOURCE = "Portefeuille";

    private final WalletRepository walletRepository;
    private final TransactionService transactionService;
    private final WalletMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public WalletResponse getByUserId(Long userId) {
        return walletRepository.findByUserId(userId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE + " de l'utilisateur", userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WalletResponse> findAll(Pageable pageable) {
        return PageResponse.from(walletRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(Long id) {
        return mapper.toBalance(findOrThrow(id));
    }

    @Override
    @Transactional
    public TransactionResponse deposit(Long id, WalletOperationRequest request) {
        return transactionService.create(
                new TransactionCreateRequest(id, TransactionType.DEPOSIT, request.amount(), request.description()));
    }

    @Override
    @Transactional
    public TransactionResponse withdraw(Long id, WalletOperationRequest request) {
        return transactionService.create(
                new TransactionCreateRequest(id, TransactionType.WITHDRAWAL, request.amount(), request.description()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getTransactions(Long id, Pageable pageable) {
        return transactionService.findByWallet(id, pageable);
    }

    private WalletEntity findOrThrow(Long id) {
        return walletRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
