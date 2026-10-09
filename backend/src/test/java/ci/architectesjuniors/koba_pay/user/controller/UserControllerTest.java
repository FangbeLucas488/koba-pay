package ci.architectesjuniors.koba_pay.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.DuplicateResourceException;
import ci.architectesjuniors.koba_pay.common.exception.GlobalExceptionHandler;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.user.controller.UserController;
import ci.architectesjuniors.koba_pay.user.dto.UserRequest;
import ci.architectesjuniors.koba_pay.user.dto.UserResponse;
import ci.architectesjuniors.koba_pay.user.service.UserService;

/**
 * Tests unitaires de {@link UserController}.
 *
 * <h3>Que teste-t-on ici ?</h3>
 * La couche HTTP uniquement : routes, codes de statut (201, 400, 404...),
 * validation des données reçues (@Valid), format du JSON renvoyé et conversion
 * des exceptions en erreurs HTTP par le {@link GlobalExceptionHandler}.
 * La logique métier, elle, est testée dans {@code UserServiceImplTest}.
 *
 * <h3>Comment simule-t-on des requêtes HTTP sans serveur ?</h3>
 * Avec <b>MockMvc</b> en mode "standalone" : on lui donne uniquement le
 * contrôleur à tester (plus notre gestionnaire d'erreurs), et il simule des
 * requêtes HTTP en mémoire. Aucun serveur, aucun contexte Spring : c'est très
 * rapide.
 * Le {@link UserService} est un mock : on décide de ce qu'il répond.
 *
 * Lancer uniquement cette classe :
 * {@code ./mvnw test -Dtest=UserControllerTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserController")
class UserControllerTest {

        // Corps de requête valide, réutilisé dans plusieurs tests.
        private static final UserRequest VALID_REQUEST = new UserRequest("Kouassi", "Yoann", "+2250712345678",
                        "yoann@mail.ci");

        // Réponse que le faux service renverra quand on lui demande un utilisateur.
        private static final UserResponse USER_RESPONSE = new UserResponse(
                        1L, "Kouassi", "Yoann", "+2250712345678", "yoann@mail.ci",
                        Instant.parse("2026-10-07T10:00:00Z"), 10L);

        // Faux service : aucune logique métier réelle n'est exécutée.
        @Mock
        private UserService userService;

        // Le vrai contrôleur, dans lequel Mockito injecte automatiquement le faux
        // service.
        @InjectMocks
        private UserController controller;

        // Convertit nos objets Java en texte JSON pour construire les corps de requête.
        private final ObjectMapper objectMapper = new ObjectMapper();

        // Le "faux navigateur" qui envoie les requêtes au contrôleur.
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(controller)
                                // Branche notre gestionnaire d'erreurs : sans lui, une exception du
                                // service ne serait pas traduite en 404 / 409 / 400 au format ApiError.
                                .setControllerAdvice(new GlobalExceptionHandler())
                                // Permet au contrôleur de comprendre ?page=...&size=...&sort=...
                                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                                .build();
        }

        // ==================================================================
        // POST /api/v1/users (création)
        // ==================================================================

        @Test
        @DisplayName("POST /users : 201 Created, en-tête Location et corps JSON")
        void create_shouldReturn201WithLocation() throws Exception {
                when(userService.create(any(UserRequest.class))).thenReturn(USER_RESPONSE);

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isCreated()) // HTTP 201
                                // Location : URL de la ressource créée (bonne pratique REST)
                                .andExpect(header().string("Location", "http://localhost/api/v1/users/1"))
                                // jsonPath("$.xxx") lit un champ dans le JSON de la réponse
                                .andExpect(jsonPath("$.id").value(1))
                                .andExpect(jsonPath("$.walletId").value(10))
                                .andExpect(jsonPath("$.email").value("yoann@mail.ci"));
        }

        @Test
        @DisplayName("POST /users : transmet bien au service les données reçues")
        void create_shouldPassRequestToService() throws Exception {
                when(userService.create(any(UserRequest.class))).thenReturn(USER_RESPONSE);

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isCreated());

                // On vérifie que le contrôleur a bien transmis l'objet désérialisé
                // (records : l'égalité compare tous les champs).
                verify(userService).create(VALID_REQUEST);
        }

        @Test
        @DisplayName("POST /users : 400 avec le détail des champs invalides, service jamais appelé")
        void create_shouldReturn400WhenPayloadIsInvalid() throws Exception {
                // Nom vide, téléphone sans +225, email mal formé : trois erreurs d'un coup.
                UserRequest invalid = new UserRequest("", "Yoann", "0712345678", "pas-un-email");

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invalid)))
                                .andExpect(status().isBadRequest()) // HTTP 400
                                .andExpect(jsonPath("$.status").value(400))
                                .andExpect(jsonPath("$.fieldErrors.lastName").exists())
                                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists())
                                .andExpect(jsonPath("$.fieldErrors.email").exists());

                // La validation bloque la requête AVANT le service : il ne doit pas être
                // appelé.
                verifyNoInteractions(userService);
        }

        /**
         * Test paramétré : le même test est exécuté une fois par valeur listée.
         * On vérifie ici que le format de téléphone ivoirien (+225 + 10 chiffres)
         * est strictement imposé.
         */
        @ParameterizedTest(name = "téléphone invalide : \"{0}\"")
        @ValueSource(strings = {
                        "0712345678", // pas de préfixe international
                        "+22507123456", // trop court (8 chiffres au lieu de 10)
                        "+225071234567890", // trop long
                        "+33612345678", // mauvais pays
                        "+225ABCDEFGHIJ", // lettres au lieu de chiffres
                        "+225 07 12 34 56 78" // espaces interdits
        })
        void create_shouldReturn400ForInvalidPhoneFormats(String phone) throws Exception {
                UserRequest request = new UserRequest("Kouassi", "Yoann", phone, "yoann@mail.ci");

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists());

                verifyNoInteractions(userService);
        }

        @Test
        @DisplayName("POST /users : 400 si le nom dépasse 100 caractères")
        void create_shouldReturn400WhenLastNameIsTooLong() throws Exception {
                UserRequest request = new UserRequest("a".repeat(101), "Yoann", "+2250712345678", "yoann@mail.ci");

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.lastName").exists());
        }

        @Test
        @DisplayName("POST /users : 400 si le JSON est mal formé")
        void create_shouldReturn400WhenBodyIsMalformed() throws Exception {
                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{ceci n'est pas du json"))
                                .andExpect(status().isBadRequest());

                verifyNoInteractions(userService);
        }

        @Test
        @DisplayName("POST /users : 409 Conflict si le téléphone ou l'email existe déjà")
        void create_shouldReturn409WhenDuplicate() throws Exception {
                // On simule le service qui détecte un doublon en levant l'exception métier.
                when(userService.create(any(UserRequest.class)))
                                .thenThrow(new DuplicateResourceException("Ce numéro de téléphone est déjà utilisé"));

                mockMvc.perform(post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isConflict()) // HTTP 409
                                .andExpect(jsonPath("$.message").value("Ce numéro de téléphone est déjà utilisé"));
        }

        // ==================================================================
        // GET /api/v1/users/{id} (consultation)
        // ==================================================================

        @Test
        @DisplayName("GET /users/{id} : 200 et profil de l'utilisateur")
        void getById_shouldReturn200() throws Exception {
                when(userService.getById(1L)).thenReturn(USER_RESPONSE);

                mockMvc.perform(get("/api/v1/users/1"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(1))
                                .andExpect(jsonPath("$.lastName").value("Kouassi"))
                                .andExpect(jsonPath("$.phoneNumber").value("+2250712345678"));
        }

        @Test
        @DisplayName("GET /users/{id} : 404 au format ApiError si l'utilisateur n'existe pas")
        void getById_shouldReturn404WhenUnknown() throws Exception {
                when(userService.getById(99L)).thenThrow(new ResourceNotFoundException("Utilisateur", 99L));

                mockMvc.perform(get("/api/v1/users/99"))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status").value(404))
                                .andExpect(jsonPath("$.error").value("Not Found"))
                                .andExpect(jsonPath("$.message").value("Utilisateur introuvable (id=99)"))
                                .andExpect(jsonPath("$.path").value("/api/v1/users/99"));
        }

        @Test
        @DisplayName("GET /users/{id} : 400 si l'id n'est pas un nombre")
        void getById_shouldReturn400WhenIdIsNotANumber() throws Exception {
                mockMvc.perform(get("/api/v1/users/abc"))
                                .andExpect(status().isBadRequest());

                verifyNoInteractions(userService);
        }

        // ==================================================================
        // GET /api/v1/users (liste paginée)
        // ==================================================================

        @Test
        @DisplayName("GET /users : 200 et page d'utilisateurs")
        void findAll_shouldReturnPage() throws Exception {
                when(userService.findAll(any(Pageable.class)))
                                .thenReturn(new PageResponse<>(List.of(USER_RESPONSE), 0, 20, 1, 1));

                mockMvc.perform(get("/api/v1/users"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].id").value(1))
                                .andExpect(jsonPath("$.totalElements").value(1))
                                .andExpect(jsonPath("$.totalPages").value(1));
        }

        @Test
        @DisplayName("GET /users : sans paramètre, applique la pagination par défaut (20, tri par id)")
        void findAll_shouldApplyDefaultPagination() throws Exception {
                // Le captor récupère le Pageable réellement construit par Spring à partir de
                // l'URL.
                ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
                when(userService.findAll(captor.capture()))
                                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

                mockMvc.perform(get("/api/v1/users")).andExpect(status().isOk());

                Pageable pageable = captor.getValue();
                assertThat(pageable.getPageNumber()).isZero();
                assertThat(pageable.getPageSize()).isEqualTo(20);
                assertThat(pageable.getSort().getOrderFor("id")).isNotNull();
        }

        @Test
        @DisplayName("GET /users?page=2&size=5 : transmet la pagination demandée au service")
        void findAll_shouldForwardRequestedPagination() throws Exception {
                ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
                when(userService.findAll(captor.capture()))
                                .thenReturn(new PageResponse<>(List.of(), 2, 5, 0, 0));

                mockMvc.perform(get("/api/v1/users?page=2&size=5")).andExpect(status().isOk());

                assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
                assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        }

        // ==================================================================
        // PUT /api/v1/users/{id} (mise à jour)
        // ==================================================================

        @Test
        @DisplayName("PUT /users/{id} : 200 et utilisateur mis à jour")
        void update_shouldReturn200() throws Exception {
                when(userService.update(1L, VALID_REQUEST)).thenReturn(USER_RESPONSE);

                mockMvc.perform(put("/api/v1/users/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.lastName").value("Kouassi"));
        }

        @Test
        @DisplayName("PUT /users/{id} : 400 si un champ est invalide")
        void update_shouldReturn400WhenPayloadIsInvalid() throws Exception {
                UserRequest invalid = new UserRequest("Kouassi", "", "+2250712345678", "yoann@mail.ci");

                mockMvc.perform(put("/api/v1/users/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invalid)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.firstName").exists());

                verifyNoInteractions(userService);
        }

        @Test
        @DisplayName("PUT /users/{id} : 404 si l'utilisateur n'existe pas")
        void update_shouldReturn404WhenUnknown() throws Exception {
                when(userService.update(99L, VALID_REQUEST))
                                .thenThrow(new ResourceNotFoundException("Utilisateur", 99L));

                mockMvc.perform(put("/api/v1/users/99")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("PUT /users/{id} : 409 si le téléphone ou l'email appartient à un autre utilisateur")
        void update_shouldReturn409WhenDuplicate() throws Exception {
                when(userService.update(1L, VALID_REQUEST))
                                .thenThrow(new DuplicateResourceException("Cet email est déjà utilisé"));

                mockMvc.perform(put("/api/v1/users/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(VALID_REQUEST)))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.message").value("Cet email est déjà utilisé"));
        }

        // ==================================================================
        // DELETE /api/v1/users/{id} (suppression)
        // ==================================================================

        @Test
        @DisplayName("DELETE /users/{id} : 204 No Content, sans corps")
        void delete_shouldReturn204() throws Exception {
                mockMvc.perform(delete("/api/v1/users/1"))
                                .andExpect(status().isNoContent()); // HTTP 204

                verify(userService).delete(1L);
        }

        @Test
        @DisplayName("DELETE /users/{id} : 409 si une règle métier bloque la suppression")
        void delete_shouldReturn409WhenBusinessRuleBlocks() throws Exception {
                // delete() ne renvoie rien (void) : on utilise doThrow(...).when(...) au lieu
                // de when(...).thenThrow(...)
                doThrow(new BusinessRuleException("Suppression impossible : solde non nul"))
                                .when(userService).delete(1L);

                mockMvc.perform(delete("/api/v1/users/1"))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.message").value("Suppression impossible : solde non nul"));
        }

        @Test
        @DisplayName("DELETE /users/{id} : 404 si l'utilisateur n'existe pas")
        void delete_shouldReturn404WhenUnknown() throws Exception {
                doThrow(new ResourceNotFoundException("Utilisateur", 99L)).when(userService).delete(99L);

                mockMvc.perform(delete("/api/v1/users/99"))
                                .andExpect(status().isNotFound());
        }
}
