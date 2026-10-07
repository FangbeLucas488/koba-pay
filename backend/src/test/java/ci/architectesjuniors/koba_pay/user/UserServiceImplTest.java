package ci.architectesjuniors.koba_pay.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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
import ci.architectesjuniors.koba_pay.user.service.UserServiceImpl;
import ci.architectesjuniors.koba_pay.wallet.entity.WalletEntity;

/**
 * Tests unitaires de {@link UserServiceImpl}.
 *
 * <h3>Qu'est-ce qu'un test unitaire ?</h3>
 * Un test unitaire vérifie UNE classe de façon isolée, sans démarrer Spring,
 * sans base de données et sans réseau. Ici on teste uniquement la logique du
 * service ; les classes dont il dépend (les repositories) sont remplacées par
 * des <b>mocks</b> : des faux objets que l'on pilote nous-mêmes.
 *
 * <h3>Comment lire ces tests ?</h3>
 * Chaque test suit le schéma "Given / When / Then" :
 * <ul>
 *   <li><b>Given</b> (étant donné) : on prépare le décor (données, comportement des mocks) ;</li>
 *   <li><b>When</b> (quand) : on appelle la méthode à tester ;</li>
 *   <li><b>Then</b> (alors) : on vérifie le résultat et les effets de bord.</li>
 * </ul>
 *
 * <h3>Les outils utilisés</h3>
 * <ul>
 *   <li><b>JUnit 5</b> : lance les méthodes annotées {@code @Test} ;</li>
 *   <li><b>Mockito</b> : crée les mocks ({@code @Mock}), programme leurs réponses
 *       ({@code when(...).thenReturn(...)}) et vérifie les appels ({@code verify(...)}) ;</li>
 *   <li><b>AssertJ</b> : écrit les vérifications de façon lisible
 *       ({@code assertThat(x).isEqualTo(y)}).</li>
 * </ul>
 *
 * Lancer uniquement cette classe : {@code ./mvnw test -Dtest=UserServiceImplTest}
 */
// Active Mockito pour cette classe : il crée les @Mock avant chaque test et
// signale les "stubs" inutilisés (un when(...) jamais déclenché = test mal écrit).
@ExtendWith(MockitoExtension.class)
@DisplayName("UserServiceImpl")
class UserServiceImplTest {

    // Requête type réutilisée par plusieurs tests.
    // Noter les majuscules dans l'email : le service doit les passer en minuscules.
    private static final UserRequest REQUEST =
            new UserRequest("Kouassi", "Yoann", "+2250712345678", "Yoann@Mail.CI");

    // Faux repository des utilisateurs : aucune vraie base n'est touchée.
    @Mock
    private UserRepository userRepository;

    // Faux repository des transactions : utilisé uniquement par la suppression
    // (pour savoir si le portefeuille a un historique).
    @Mock
    private TransactionRepository transactionRepository;

    // La classe testée. On la construit à la main dans setUp() avec les mocks.
    private UserServiceImpl service;

    // Exécutée AVANT CHAQUE test : chaque test repart d'un service neuf,
    // donc les tests sont indépendants les uns des autres.
    @BeforeEach
    void setUp() {
        // Le UserMapper est un simple convertisseur sans dépendance : on utilise
        // le vrai plutôt qu'un mock, ce qui teste aussi la conversion en passant.
        service = new UserServiceImpl(userRepository, transactionRepository, new UserMapper());
    }

    // ------------------------------------------------------------------
    // Méthode utilitaire : fabrique un utilisateur "tel qu'il serait en base"
    // avec son portefeuille (id 10) et le solde demandé.
    // ------------------------------------------------------------------
    private UserEntity user(Long id, BigDecimal walletBalance) {
        WalletEntity wallet = new WalletEntity();
        wallet.setId(10L);
        wallet.setBalance(walletBalance);

        UserEntity user = UserEntity.builder()
                .id(id)
                .lastName("Kouassi")
                .firstName("Yoann")
                .phoneNumber("+2250712345678")
                .email("yoann@mail.ci")
                .createdAt(Instant.now())
                .build();
        // attachWallet relie les deux côtés de la relation (user <-> wallet)
        user.attachWallet(wallet);
        return user;
    }

    // ==================================================================
    //  CRÉATION
    // ==================================================================

    @Test
    @DisplayName("create : enregistre l'utilisateur avec un portefeuille vide en XOF")
    void create_shouldPersistUserWithEmptyXofWallet() {
        // GIVEN : le téléphone et l'email ne sont pas encore utilisés.
        // L'email est cherché en MINUSCULES car le service le normalise avant.
        when(userRepository.existsByPhoneNumber("+2250712345678")).thenReturn(false);
        when(userRepository.existsByEmail("yoann@mail.ci")).thenReturn(false);
        // save() renvoie l'objet reçu (comme le ferait JPA, en ajoutant un id).
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // WHEN
        UserResponse response = service.create(REQUEST);

        // THEN : on "capture" l'entité réellement envoyée à save() pour l'inspecter.
        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        UserEntity saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("yoann@mail.ci");      // email normalisé
        assertThat(saved.getWallet()).isNotNull();                    // wallet créé automatiquement
        assertThat(saved.getWallet().getUser()).isSameAs(saved);      // relation bidirectionnelle OK
        // isEqualByComparingTo : compare la valeur d'un BigDecimal (0 == 0.00)
        assertThat(saved.getWallet().getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(saved.getWallet().getCurrency()).isEqualTo("XOF");
        assertThat(response.phoneNumber()).isEqualTo("+2250712345678");
    }

    @Test
    @DisplayName("create : supprime les espaces autour du nom et du prénom")
    void create_shouldTrimNames() {
        when(userRepository.existsByPhoneNumber("+2250712345678")).thenReturn(false);
        when(userRepository.existsByEmail("yoann@mail.ci")).thenReturn(false);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = service.create(
                new UserRequest("  Kouassi  ", " Yoann ", "+2250712345678", "yoann@mail.ci"));

        assertThat(response.lastName()).isEqualTo("Kouassi");
        assertThat(response.firstName()).isEqualTo("Yoann");
    }

    @Test
    @DisplayName("create : refuse un téléphone déjà utilisé (et ne sauvegarde rien)")
    void create_shouldRejectDuplicatePhone() {
        when(userRepository.existsByPhoneNumber("+2250712345678")).thenReturn(true);

        // assertThatThrownBy : vérifie que l'appel lève bien l'exception attendue
        assertThatThrownBy(() -> service.create(REQUEST))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("téléphone");

        // never() : on s'assure que save() n'a JAMAIS été appelé
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("create : refuse un email déjà utilisé (et ne sauvegarde rien)")
    void create_shouldRejectDuplicateEmail() {
        when(userRepository.existsByPhoneNumber("+2250712345678")).thenReturn(false);
        when(userRepository.existsByEmail("yoann@mail.ci")).thenReturn(true);

        assertThatThrownBy(() -> service.create(REQUEST))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");

        verify(userRepository, never()).save(any());
    }

    // ==================================================================
    //  LECTURE
    // ==================================================================

    @Test
    @DisplayName("getById : retourne le profil avec l'id du portefeuille")
    void getById_shouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));

        UserResponse response = service.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("yoann@mail.ci");
        assertThat(response.walletId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("getById : lève ResourceNotFoundException si l'id n'existe pas")
    void getById_shouldThrowWhenUnknown() {
        // Optional.empty() = "rien trouvé en base"
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("findAll : convertit la page d'entités en page de DTOs")
    void findAll_shouldMapPage() {
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(user(1L, BigDecimal.ZERO)), pageable, 1));

        PageResponse<UserResponse> page = service.findAll(pageable);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(1L);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.page()).isZero();
    }

    @Test
    @DisplayName("findAll : retourne une page vide quand il n'y a aucun utilisateur")
    void findAll_shouldReturnEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        PageResponse<UserResponse> page = service.findAll(pageable);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isZero();
    }

    // ==================================================================
    //  MISE À JOUR
    // ==================================================================

    @Test
    @DisplayName("update : remplace tous les champs (nom nettoyé, email en minuscules)")
    void update_shouldReplaceFields() {
        UserRequest request = new UserRequest(" Traoré ", "Awa", "+2250505050505", "Awa@Mail.ci");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));
        // "AndIdNot" = "pris par un AUTRE utilisateur que celui qu'on modifie"
        when(userRepository.existsByPhoneNumberAndIdNot("+2250505050505", 1L)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot("awa@mail.ci", 1L)).thenReturn(false);

        UserResponse response = service.update(1L, request);

        assertThat(response.lastName()).isEqualTo("Traoré");
        assertThat(response.firstName()).isEqualTo("Awa");
        assertThat(response.phoneNumber()).isEqualTo("+2250505050505");
        assertThat(response.email()).isEqualTo("awa@mail.ci");
    }

    @Test
    @DisplayName("update : un utilisateur peut conserver son propre téléphone et son propre email")
    void update_shouldAllowKeepingOwnPhoneAndEmail() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));
        // Les méthodes "AndIdNot" excluent l'utilisateur lui-même : elles renvoient false
        // même si c'est son propre numéro, donc aucune erreur de doublon.
        when(userRepository.existsByPhoneNumberAndIdNot("+2250712345678", 1L)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot("yoann@mail.ci", 1L)).thenReturn(false);

        UserResponse response = service.update(1L, REQUEST);

        assertThat(response.phoneNumber()).isEqualTo("+2250712345678");
    }

    @Test
    @DisplayName("update : refuse un téléphone appartenant à un autre utilisateur")
    void update_shouldRejectPhoneUsedByAnotherUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));
        when(userRepository.existsByPhoneNumberAndIdNot("+2250712345678", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, REQUEST))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("téléphone");
    }

    @Test
    @DisplayName("update : refuse un email appartenant à un autre utilisateur")
    void update_shouldRejectEmailUsedByAnotherUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));
        when(userRepository.existsByPhoneNumberAndIdNot("+2250712345678", 1L)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot("yoann@mail.ci", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, REQUEST))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");
    }

    @Test
    @DisplayName("update : lève ResourceNotFoundException si l'utilisateur n'existe pas")
    void update_shouldThrowWhenUnknown() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, REQUEST))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ==================================================================
    //  SUPPRESSION
    // ==================================================================

    @Test
    @DisplayName("delete : supprime l'utilisateur si solde = 0 et aucun historique")
    void delete_shouldRemoveUserWithEmptyWalletAndNoHistory() {
        UserEntity user = user(1L, BigDecimal.ZERO);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(transactionRepository.existsByWalletId(10L)).thenReturn(false);

        service.delete(1L);

        verify(userRepository).delete(user);
    }

    @Test
    @DisplayName("delete : refuse si le solde est positif (et n'interroge même pas l'historique)")
    void delete_shouldRefuseWhenBalanceIsPositive() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, new BigDecimal("500"))));

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("500");

        verify(userRepository, never()).delete(any());
        // Le contrôle du solde passe avant celui de l'historique : le repository
        // des transactions ne doit donc pas avoir été sollicité.
        verifyNoInteractions(transactionRepository);
    }

    @Test
    @DisplayName("delete : refuse si le portefeuille possède un historique de transactions")
    void delete_shouldRefuseWhenHistoryExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, BigDecimal.ZERO)));
        when(transactionRepository.existsByWalletId(10L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("historique");

        verify(userRepository, never()).delete(any());
    }

    @Test
    @DisplayName("delete : lève ResourceNotFoundException si l'utilisateur n'existe pas")
    void delete_shouldThrowWhenUnknown() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).delete(any());
    }
}
