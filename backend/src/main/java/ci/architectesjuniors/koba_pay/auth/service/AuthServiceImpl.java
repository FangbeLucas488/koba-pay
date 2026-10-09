package ci.architectesjuniors.koba_pay.auth.service;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ci.architectesjuniors.koba_pay.auth.dto.AuthResponse;
import ci.architectesjuniors.koba_pay.auth.dto.LoginRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RegisterRequest;
import ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException;
import ci.architectesjuniors.koba_pay.common.exception.InvalidCredentialsException;
import ci.architectesjuniors.koba_pay.common.exception.TooManyAttemptsException;
import ci.architectesjuniors.koba_pay.common.security.JwtService;
import ci.architectesjuniors.koba_pay.common.util.Identifiers;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.user.mapper.UserMapper;
import ci.architectesjuniors.koba_pay.user.repository.UserRepository;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String PHONE_TAKEN = "Ce numéro de téléphone est déjà utilisé";
    private static final String EMAIL_TAKEN = "Cet email est déjà utilisé";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService attempts;
    private final UserMapper mapper;
    /**
     * Hash factice : même coût BCrypt si l'utilisateur n'existe pas (anti timing
     * attack).
     */
    private final String dummyHash;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
            LoginAttemptService attempts, UserMapper mapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.attempts = attempts;
        this.mapper = mapper;
        this.dummyHash = passwordEncoder.encode("koba-pay-dummy-password");
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String phone = Identifiers.normalizePhone(request.phoneNumber());
        String email = Identifiers.normalizeEmail(request.email());
        if (userRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException(PHONE_TAKEN);
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException(EMAIL_TAKEN);
        }

        UserEntity user = UserEntity.builder()
                .lastName(request.lastName().trim())
                .firstName(request.firstName().trim())
                .phoneNumber(phone)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.USER) // jamais fourni par le client
                .build();
        user.attachWallet(new WalletEntity());

        UserEntity saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) { // inscription concurrente : la contrainte unique rattrape
            throw new DuplicateResourceException("Téléphone ou email déjà utilisé");
        }
        return toAuthResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        boolean byEmail = identifier.contains("@");
        String key = byEmail ? Identifiers.normalizeEmail(identifier) : Identifiers.normalizePhone(identifier);

        if (attempts.isLocked(key)) {
            throw new TooManyAttemptsException();
        }

        Optional<UserEntity> found = byEmail ? userRepository.findByEmail(key)
                : userRepository.findByPhoneNumber(key);
        boolean valid = passwordEncoder.matches(request.password(),
                found.map(UserEntity::getPasswordHash).orElse(dummyHash));

        if (found.isEmpty() || !valid) {
            attempts.recordFailure(key); // compté aussi pour les comptes inexistants : pas d'énumération
            throw new InvalidCredentialsException();
        }
        attempts.reset(key);
        return toAuthResponse(found.get());
    }

    private AuthResponse toAuthResponse(UserEntity user) {
        return new AuthResponse(jwtService.generate(user.getId(), user.getRole()), "Bearer",
                jwtService.expiresInSeconds(), mapper.toResponse(user));
    }
}