package ci.architectjuniors.kobapay.user.service;

import ci.architectjuniors.kobapay.user.dto.CreateUserRequest;
import ci.architectjuniors.kobapay.user.dto.CreatedUserResponse;
import ci.architectjuniors.kobapay.user.dto.UserResponse;
import ci.architectjuniors.kobapay.user.entity.User;
import ci.architectjuniors.kobapay.user.exception.DuplicatePhoneNumberException;
import ci.architectjuniors.kobapay.user.exception.UserNotFoundException;
import ci.architectjuniors.kobapay.user.mapper.UserMapper;
import ci.architectjuniors.kobapay.user.repository.UserRepository;
import ci.architectjuniors.kobapay.wallet.service.WalletService;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Orchestration des inscriptions, normalisations et lectures du domaine utilisateur. */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    private final UserMapper userMapper;
    private final WalletService walletService;
    private final Clock applicationClock;

    /** Enregistre le profil et son portefeuille dans une même transaction. */
    @Transactional
    public CreatedUserResponse create(CreateUserRequest request) {
        String canonicalPhoneNumber = phoneNumberNormalizer.normalize(request.getPhoneNumber());
        if (userRepository.existsByPhoneNumber(canonicalPhoneNumber)) {
            throw new DuplicatePhoneNumberException();
        }

        User user = userMapper.toEntity(request, canonicalPhoneNumber);
        user.setRegistrationDate(applicationClock.instant());

        // Le flush révèle immédiatement un doublon SQL avant la création du portefeuille lié.
        User persistedUser = userRepository.saveAndFlush(user);
        UUID walletId = walletService.createForUser(persistedUser);
        return new CreatedUserResponse(persistedUser.getId(), walletId);
    }

    /** Retourne le DTO public du profil ou une erreur métier si son identifiant est inconnu. */
    @Transactional(readOnly = true)
    public UserResponse get(UUID userId) {
        return userRepository.findById(userId)
                .map(userMapper::toResponse)
                .orElseThrow(UserNotFoundException::new);
    }
}
