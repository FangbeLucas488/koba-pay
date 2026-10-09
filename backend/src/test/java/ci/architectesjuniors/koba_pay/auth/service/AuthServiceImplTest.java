package ci.architectesjuniors.koba_pay.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import ci.architectesjuniors.koba_pay.auth.dto.AuthResponse;
import ci.architectesjuniors.koba_pay.auth.dto.LoginRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RefreshRequest;
import ci.architectesjuniors.koba_pay.auth.dto.RegisterRequest;
import ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException;
import ci.architectesjuniors.koba_pay.common.exception.InvalidCredentialsException;
import ci.architectesjuniors.koba_pay.common.exception.InvalidRefreshTokenException;
import ci.architectesjuniors.koba_pay.common.exception.TooManyAttemptsException;
import ci.architectesjuniors.koba_pay.common.security.JwtService;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;
import ci.architectesjuniors.koba_pay.user.entity.Role;
import ci.architectesjuniors.koba_pay.user.entity.UserEntity;
import ci.architectesjuniors.koba_pay.user.mapper.UserMapper;
import ci.architectesjuniors.koba_pay.user.repository.UserRepository;

/**
 * Tests unitaires d'AuthServiceImpl : toutes les dépendances sont simulées
 * (mocks),
 * aucune base de données ni serveur n'est démarré. On vérifie uniquement la
 * logique du service.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String PHONE = "+2250701020304";
    private static final String EMAIL = "yoann@kobapay.ci";

    @Mock
    UserRepository userRepository;
    @Mock
    PasswordEncoder passwordEncoder;
    @Mock
    JwtService jwtService;
    @Mock // NOUVEAU : gère les refresh tokens (testé séparément dans
          // RefreshTokenServiceTest)
    RefreshTokenService refreshTokenService;
    @Mock
    LoginAttemptService attempts;
    @Mock
    UserMapper mapper;

    AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        // MODIFIÉ : refreshTokenService est le 4e paramètre du constructeur
        service = new AuthServiceImpl(userRepository, passwordEncoder, jwtService, refreshTokenService, attempts,
                mapper);
    }

    private static RegisterRequest registerRequest() {
        return new RegisterRequest("  Emmanuel ", " Yoann", "0701020304", "  Yoann@KobaPay.ci ", "Secret123");
    }

    private static UserEntity storedUser() {
        return UserEntity.builder().id(1L).lastName("Emmanuel").firstName("Yoann")
                .phoneNumber(PHONE).email(EMAIL).passwordHash("hash").role(Role.USER).build();
    }

    // ---------- register ----------

    @Test
    void register_success_hashesPasswordNormalizesDataAndCreatesWallet() {
        when(passwordEncoder.encode("Secret123")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(UserEntity.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.generate(any(), eq(Role.USER))).thenReturn("jwt");
        when(jwtService.expiresInSeconds()).thenReturn(3600L); // MODIFIÉ : 1h
        when(refreshTokenService.issue(any())).thenReturn("refresh"); // NOUVEAU
        UserResponse userResponse = mock(UserResponse.class);
        when(mapper.toResponse(any(UserEntity.class))).thenReturn(userResponse);

        AuthResponse response = service.register(registerRequest());

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).saveAndFlush(captor.capture());
        UserEntity saved = captor.getValue();
        assertThat(saved.getPasswordHash()).isEqualTo("hash").isNotEqualTo("Secret123");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getPhoneNumber()).isEqualTo(PHONE);
        assertThat(saved.getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getLastName()).isEqualTo("Emmanuel");
        assertThat(saved.getWallet()).isNotNull();
        assertThat(saved.getWallet().getUser()).isSameAs(saved);
        assertThat(response.accessToken()).isEqualTo("jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.user()).isSameAs(userResponse);
        assertThat(response.refreshToken()).isEqualTo("refresh"); // NOUVEAU
    }

    @Test
    void register_phoneAlreadyUsed_throwsDuplicate() {
        when(userRepository.existsByPhoneNumber(PHONE)).thenReturn(true);

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(refreshTokenService); // NOUVEAU : aucune session créée en cas d'échec
    }

    @Test
    void register_emailAlreadyUsed_throwsDuplicate() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void register_concurrentInsert_isTranslatedToDuplicate() {
        when(userRepository.saveAndFlush(any(UserEntity.class)))
                .thenThrow(new DataIntegrityViolationException("uk_users_email"));

        assertThatThrownBy(() -> service.register(registerRequest()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    // ---------- login ----------

    @Test
    void login_byPhone_success_resetsAttemptsAndIssuesRefreshToken() {
        when(userRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches("Secret123", "hash")).thenReturn(true);
        when(jwtService.generate(1L, Role.USER)).thenReturn("jwt");
        when(refreshTokenService.issue(1L)).thenReturn("refresh"); // NOUVEAU

        AuthResponse response = service.login(new LoginRequest("0701020304", "Secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh"); // NOUVEAU
        verify(attempts).reset(PHONE);
        verify(attempts, never()).recordFailure(any());
    }

    @Test
    void login_byEmail_isCaseInsensitive() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches("Secret123", "hash")).thenReturn(true);
        when(jwtService.generate(1L, Role.USER)).thenReturn("jwt");

        AuthResponse response = service.login(new LoginRequest(" Yoann@KobaPay.ci ", "Secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt");
        verify(attempts).reset(EMAIL);
    }

    @Test
    void login_wrongPassword_recordsFailureAndThrows() {
        when(userRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches("Mauvais123", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("0701020304", "Mauvais123")))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(attempts).recordFailure(PHONE);
        verify(attempts, never()).reset(any());
        verify(jwtService, never()).generate(any(), any());
        verifyNoInteractions(refreshTokenService); // NOUVEAU : mauvais mot de passe = pas de refresh token
    }

    @Test
    void login_unknownUser_stillChecksPasswordAndThrowsSameError() {
        when(userRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("0701020304", "Secret123")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Identifiants invalides");

        verify(passwordEncoder).matches(eq("Secret123"), any()); // temps de réponse équivalent
        verify(attempts).recordFailure(PHONE);
    }

    @Test
    void login_lockedAccount_throwsTooManyAttemptsWithoutHittingDatabase() {
        when(attempts.isLocked(PHONE)).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginRequest("0701020304", "Secret123")))
                .isInstanceOf(TooManyAttemptsException.class);

        verifyNoInteractions(userRepository);
        verifyNoInteractions(refreshTokenService); // NOUVEAU
    }

    // ---------- refresh (NOUVEAU) ----------

    @Test
    void refresh_valid_returnsNewAccessAndRefreshTokens() {
        // La rotation (vérifier + consommer l'ancien + créer le nouveau) est simulée :
        // son vrai comportement est testé dans RefreshTokenServiceTest.
        when(refreshTokenService.rotate("old"))
                .thenReturn(new RefreshTokenService.Rotation(1L, "newRefresh"));
        when(userRepository.findById(1L)).thenReturn(Optional.of(storedUser()));
        when(jwtService.generate(1L, Role.USER)).thenReturn("newJwt");
        when(jwtService.expiresInSeconds()).thenReturn(3600L);

        AuthResponse response = service.refresh(new RefreshRequest("old"));

        assertThat(response.accessToken()).isEqualTo("newJwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.refreshToken()).isEqualTo("newRefresh");
        assertThat(response.user()).isNull(); // le client a déjà le profil depuis le login
    }

    @Test
    void refresh_invalidToken_propagatesExceptionWithoutTouchingUsers() {
        when(refreshTokenService.rotate("bad")).thenThrow(new InvalidRefreshTokenException());

        assertThatThrownBy(() -> service.refresh(new RefreshRequest("bad")))
                .isInstanceOf(InvalidRefreshTokenException.class);

        verifyNoInteractions(userRepository);
        verify(jwtService, never()).generate(any(), any());
    }

    @Test
    void refresh_userDeletedMeanwhile_throwsInvalidRefreshToken() {
        // Le token est valide mais le compte n'existe plus : aucun accessToken ne doit
        // être émis.
        when(refreshTokenService.rotate("old"))
                .thenReturn(new RefreshTokenService.Rotation(1L, "newRefresh"));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.refresh(new RefreshRequest("old")))
                .isInstanceOf(InvalidRefreshTokenException.class);

        verify(jwtService, never()).generate(any(), any());
    }

    // ---------- logout (NOUVEAU) ----------

    @Test
    void logout_revokesTheSession() {
        service.logout("tok");

        verify(refreshTokenService).revoke("tok");
    }
}