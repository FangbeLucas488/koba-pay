// Coordinates profile registration, retrieval, phone normalization, and wallet provisioning.
package com.kobapay.user.service;

// Returns both identifiers created during user onboarding.
import com.kobapay.user.dto.CreatedUserResponse;
// Carries the validated profile request.
import com.kobapay.user.dto.CreateUserRequest;
// Maps profile entities to DTOs.
import com.kobapay.user.mapper.UserMapper;
// Uses the user persistence port.
import com.kobapay.user.repository.UserRepository;
// Represents duplicate phone conflicts.
import com.kobapay.user.exception.DuplicatePhoneNumberException;
// Represents unknown profile lookups.
import com.kobapay.user.exception.UserNotFoundException;
// Connects successful registration to automatic wallet creation.
import com.kobapay.wallet.service.WalletService;
// Defines atomic registration and read-only retrieval transactions.
import org.springframework.transaction.annotation.Transactional;
// Provides UUID resource identifiers.
import java.util.UUID;
// Registers this application service with Spring.
import org.springframework.stereotype.Service;

/** Coordinates user-domain operations and atomically creates each new wallet. */
@Service
public class UserService {
    // Persists user profiles and checks canonical phone uniqueness.
    private final UserRepository userRepository;
    // Normalizes supported Cote d'Ivoire mobile formats.
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    // Maps user input and entities at the module boundary.
    private final UserMapper userMapper;
    // Creates the wallet in the same database transaction as registration.
    private final WalletService walletService;

    /** Receives the module ports and stateless domain mapping collaborators. */
    public UserService(UserRepository userRepository, PhoneNumberNormalizer phoneNumberNormalizer, UserMapper userMapper, WalletService walletService) {
        // Retains access to persisted profiles.
        this.userRepository = userRepository;
        // Retains the single canonical phone transformation.
        this.phoneNumberNormalizer = phoneNumberNormalizer;
        // Retains the profile transport mapper.
        this.userMapper = userMapper;
        // Retains automatic wallet provisioning.
        this.walletService = walletService;
    }

    /** Registers a profile and its zero-balance wallet as one atomic operation. */
    @Transactional
    public CreatedUserResponse create(CreateUserRequest request) {
        // Canonicalizes the number before checking uniqueness or persisting it.
        String phoneNumber = phoneNumberNormalizer.normalize(request.phoneNumber());
        // Rejects already registered canonical numbers with a domain conflict.
        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            // Uses the same conflict type for differently formatted duplicate inputs.
            throw new DuplicatePhoneNumberException();
        }
        // Builds an entity from validated client fields and the canonical number.
        var user = userMapper.toEntity(request, phoneNumber);
        // Flushes now so a database-level uniqueness race is raised in this transaction.
        var savedUser = userRepository.saveAndFlush(user);
        // Creates the wallet before the enclosing registration transaction commits.
        UUID walletId = walletService.createForUser(savedUser);
        // Returns both generated ids expected by the Angular registration flow.
        return new CreatedUserResponse(savedUser.getId(), walletId);
    }

    /** Returns a profile DTO or a domain 404 for an unknown UUID. */
    @Transactional(readOnly = true)
    public com.kobapay.user.dto.UserResponse get(UUID userId) {
        // Resolves the profile and keeps entities internal to application services.
        return userRepository.findById(userId)
                // Converts a missing database row into the user-specific not-found error.
                .map(userMapper::toResponse)
                // Uses a stable domain error for the global RFC 9457 handler.
                .orElseThrow(UserNotFoundException::new);
    }
}
