package ci.architectesjuniors.koba_pay.user.service;

import java.math.BigDecimal;
import java.util.Locale;

import ci.architectesjuniors.koba_pay.common.util.Identifiers;
import ci.architectesjuniors.koba_pay.user.dto.UserUpdateRequest;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse create(UserRequest request) {
        String phone = Identifiers.normalizePhone(request.phoneNumber());
        String email = Identifiers.normalizeEmail(request.email());
        if (userRepository.existsByPhoneNumber(phone)) throw new DuplicateResourceException(PHONE_TAKEN);
        if (userRepository.existsByEmail(email)) throw new DuplicateResourceException(EMAIL_TAKEN);

        UserEntity user = UserEntity.builder()
                .lastName(request.lastName().trim())
                .firstName(request.firstName().trim())
                .phoneNumber(phone)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .build();
        user.attachWallet(new WalletEntity());
        try {
            return mapper.toResponse(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("Téléphone ou email déjà utilisé");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return mapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> findAll(String search, Role role,Pageable pageable) {
        String s = search == null ? "" : search.trim();
        String term = s.isEmpty() ? "" : "%" + s.toLowerCase(Locale.ROOT) + "%";
        String phone = "%" + s.replaceAll("\\s+", "") + "%";
        return PageResponse.from(userRepository.search(role, term, phone, pageable).map(mapper::toResponse));
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, Long actingUserId) {
        UserEntity user = findOrThrow(id);
        String phone = Identifiers.normalizePhone(request.phoneNumber());
        String email = Identifiers.normalizeEmail(request.email());
        if (userRepository.existsByPhoneNumberAndIdNot(phone, id)) throw new DuplicateResourceException(PHONE_TAKEN);
        if (userRepository.existsByEmailAndIdNot(email, id)) throw new DuplicateResourceException(EMAIL_TAKEN);
        if (id.equals(actingUserId) && request.role() != Role.ADMIN) {
            throw new BusinessRuleException("Vous ne pouvez pas retirer votre propre rôle administrateur");
        }

        user.setLastName(request.lastName().trim());
        user.setFirstName(request.firstName().trim());
        user.setPhoneNumber(phone);
        user.setEmail(email);
        user.setRole(request.role());
        return mapper.toResponse(user);
    }

    @Override
    @Transactional
    public void delete(Long id, Long actingUserId) {
        if (id.equals(actingUserId)) {
            throw new BusinessRuleException("Vous ne pouvez pas supprimer votre propre compte");
        }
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
