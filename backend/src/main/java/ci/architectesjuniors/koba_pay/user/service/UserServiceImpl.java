package ci.architectesjuniors.koba_pay.user.service;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.repository.TransactionRepository;
import ci.architectesjuniors.koba_pay.user.dto.UserRequest;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.user.mapper.UserMapper;
import ci.architectesjuniors.koba_pay.user.repository.UserRepository;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String RESOURCE = "Utilisateur";
    private static final String PHONE_TAKEN = "Ce numéro de téléphone est déjà utilisé";
    private static final String EMAIL_TAKEN = "Cet email est déjà utilisé";

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final UserMapper mapper;

    @Override
    @Transactional
    public UserResponse create(UserRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByPhoneNumber(request.phoneNumber())) {
            throw new DuplicateResourceException(PHONE_TAKEN);
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException(EMAIL_TAKEN);
        }

        UserEntity user = UserEntity.builder()
                .lastName(request.lastName().trim())
                .firstName(request.firstName().trim())
                .phoneNumber(request.phoneNumber())
                .email(email)
                .build();
        user.attachWallet(new WalletEntity());

        return mapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findAll(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        UserEntity user = findOrThrow(id);
        String email = normalizeEmail(request.email());
        if (userRepository.existsByPhoneNumberAndIdNot(request.phoneNumber(), id)) {
            throw new DuplicateResourceException(PHONE_TAKEN);
        }
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException(EMAIL_TAKEN);
        }

        user.setLastName(request.lastName().trim());
        user.setFirstName(request.firstName().trim());
        user.setPhoneNumber(request.phoneNumber());
        user.setEmail(email);
        return mapper.toResponse(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        UserEntity user = findOrThrow(id);
        WalletEntity wallet = user.getWallet();
        if (wallet != null) {
            if (wallet.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                throw new BusinessRuleException(
                        "Suppression impossible : le portefeuille a encore un solde de %s XOF"
                                .formatted(wallet.getBalance()));
            }
            if (transactionRepository.existsByWalletId(wallet.getId())) {
                throw new BusinessRuleException(
                        "Suppression impossible : le portefeuille possède un historique de transactions");
            }
        }
        userRepository.delete(user);
    }

    private UserEntity findOrThrow(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
