package ci.architectesjuniors.koba_pay.transaction.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import ci.architectesjuniors.koba_pay.common.dto.PageResponse;
import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.GlobalExceptionHandler;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.controller.TransactionController;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;

/**
 * Tests unitaires de {@link TransactionController}.
 *
 * <h3>Principe (identique aux autres contrôleurs)</h3>
 * MockMvc simule des requêtes HTTP en mémoire, sans serveur ni base de données.
 * Le {@link TransactionService} est un mock : on lui dicte ses réponses et on
 * vérifie que le contrôleur renvoie le bon code HTTP et le bon JSON, et qu'il
 * refuse les données invalides AVANT d'appeler le service.
 *
 * <h3>Codes HTTP rencontrés</h3>
 * 200 OK, 201 Created, 204 No Content (suppression), 400 Bad Request (données
 * invalides), 404 Not Found, 409 Conflict (règle métier), 422 Unprocessable
 * Entity (solde insuffisant).
 *
 * Lancer uniquement cette classe :
 * {@code ./mvnw test -Dtest=TransactionControllerTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionController")
class TransactionControllerTest {

        // Référence publique fixe pour pouvoir la retrouver dans les URLs et le JSON.
        private static final UUID REFERENCE = UUID.fromString("3f2b8c1e-5d4a-4e9b-8a7c-1d2e3f4a5b6c");

        // Transaction de test : dépôt de 1000 XOF, solde après = 3500
        private static final TransactionResponse TRANSACTION = new TransactionResponse(
                        100L, REFERENCE, 1L, TransactionType.DEPOSIT, TransactionStatus.SUCCESS,
                        new BigDecimal("1000"), new BigDecimal("3500"), "Dépôt",
                        Instant.parse("2026-10-07T10:00:00Z"));

        @Mock
        private TransactionService transactionService;

        @InjectMocks
        private TransactionController controller;

        private final ObjectMapper objectMapper = new ObjectMapper();
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(controller)
                                .setControllerAdvice(new GlobalExceptionHandler()) // traduit les exceptions en erreurs
                                                                                   // HTTP
                                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver()) // comprend
                                                                                                         // ?page=&size=&sort=
                                .build();
        }

        // Utilitaire : JSON d'une demande de création de transaction sur le
        // portefeuille 1.
        private String createJson(TransactionType type, BigDecimal amount) throws Exception {
                return objectMapper.writeValueAsString(new TransactionCreateRequest(1L, type, amount, "Dépôt"));
        }

        // ==================================================================
        // POST /api/v1/transactions (création)
        // ==================================================================

        @Test
        @DisplayName("POST /transactions : 201 Created, en-tête Location et corps JSON")
        void create_shouldReturn201WithLocation() throws Exception {
                when(transactionService.create(any(TransactionCreateRequest.class))).thenReturn(TRANSACTION);

                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.DEPOSIT, new BigDecimal("1000"))))
                                .andExpect(status().isCreated())
                                .andExpect(header().string("Location", "http://localhost/api/v1/transactions/100"))
                                .andExpect(jsonPath("$.id").value(100))
                                .andExpect(jsonPath("$.reference").value(REFERENCE.toString()))
                                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                                .andExpect(jsonPath("$.status").value("SUCCESS"))
                                .andExpect(jsonPath("$.balanceAfter").value(3500));
        }

        @Test
        @DisplayName("POST /transactions : transmet bien les données reçues au service")
        void create_shouldPassRequestToService() throws Exception {
                when(transactionService.create(any(TransactionCreateRequest.class))).thenReturn(TRANSACTION);

                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.WITHDRAWAL, new BigDecimal("250"))))
                                .andExpect(status().isCreated());

                ArgumentCaptor<TransactionCreateRequest> captor = ArgumentCaptor
                                .forClass(TransactionCreateRequest.class);
                verify(transactionService).create(captor.capture());
                assertThat(captor.getValue().walletId()).isEqualTo(1L);
                assertThat(captor.getValue().type()).isEqualTo(TransactionType.WITHDRAWAL);
                assertThat(captor.getValue().amount()).isEqualByComparingTo("250");
        }

        @Test
        @DisplayName("POST /transactions : 400 si le type est absent")
        void create_shouldReturn400WhenTypeIsMissing() throws Exception {
                // type = null dans l'objet => le champ est envoyé à null dans le JSON
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(null, new BigDecimal("1000"))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.type").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions : 400 si le type est inconnu (ex. TRANSFER)")
        void create_shouldReturn400WhenTypeIsUnknown() throws Exception {
                // JSON écrit à la main : "TRANSFER" n'existe pas dans l'enum TransactionType.
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"walletId\":1,\"type\":\"TRANSFER\",\"amount\":1000}"))
                                .andExpect(status().isBadRequest());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions : 400 si le portefeuille n'est pas précisé")
        void create_shouldReturn400WhenWalletIdIsMissing() throws Exception {
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"type\":\"DEPOSIT\",\"amount\":1000}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.walletId").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions : 400 si le montant est négatif, nul ou décimal")
        void create_shouldReturn400WhenAmountIsInvalid() throws Exception {
                // Montant négatif
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.DEPOSIT, new BigDecimal("-10"))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                // Montant nul
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.DEPOSIT, BigDecimal.ZERO)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                // Montant avec décimales : le XOF n'a pas de centimes
                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"walletId\":1,\"type\":\"DEPOSIT\",\"amount\":10.5}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions : 404 si le portefeuille n'existe pas")
        void create_shouldReturn404WhenWalletIsUnknown() throws Exception {
                when(transactionService.create(any(TransactionCreateRequest.class)))
                                .thenThrow(new ResourceNotFoundException("Portefeuille", 1L));

                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.DEPOSIT, new BigDecimal("1000"))))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.message").value("Portefeuille introuvable (id=1)"));
        }

        @Test
        @DisplayName("POST /transactions : 422 si le solde est insuffisant pour un retrait")
        void create_shouldReturn422WhenBalanceIsInsufficient() throws Exception {
                when(transactionService.create(any(TransactionCreateRequest.class)))
                                .thenThrow(new InsufficientBalanceException(new BigDecimal("100"),
                                                new BigDecimal("1000")));

                mockMvc.perform(post("/api/v1/transactions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createJson(TransactionType.WITHDRAWAL, new BigDecimal("1000"))))
                                .andExpect(status().isUnprocessableEntity())
                                .andExpect(jsonPath("$.status").value(422));
        }

        // ==================================================================
        // GET /api/v1/transactions (liste paginée)
        // ==================================================================

        @Test
        @DisplayName("GET /transactions : 200 et page de transactions")
        void findAll_shouldReturnPage() throws Exception {
                when(transactionService.findAll(any(Pageable.class)))
                                .thenReturn(new PageResponse<>(List.of(TRANSACTION), 0, 20, 1, 1));

                mockMvc.perform(get("/api/v1/transactions"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].id").value(100))
                                .andExpect(jsonPath("$.totalElements").value(1));
        }

        @Test
        @DisplayName("GET /transactions : tri par défaut = plus récentes d'abord (createdAt DESC), 20 par page")
        void findAll_shouldApplyDefaultSortAndSize() throws Exception {
                ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
                when(transactionService.findAll(captor.capture()))
                                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

                mockMvc.perform(get("/api/v1/transactions")).andExpect(status().isOk());

                Pageable pageable = captor.getValue();
                assertThat(pageable.getPageSize()).isEqualTo(20);
                assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
                assertThat(pageable.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        }

        // ==================================================================
        // GET /api/v1/transactions/{id} et /reference/{reference}
        // ==================================================================

        @Test
        @DisplayName("GET /transactions/{id} : 200 et transaction")
        void getById_shouldReturn200() throws Exception {
                when(transactionService.getById(100L)).thenReturn(TRANSACTION);

                mockMvc.perform(get("/api/v1/transactions/100"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                                .andExpect(jsonPath("$.walletId").value(1));
        }

        @Test
        @DisplayName("GET /transactions/{id} : 404 si la transaction n'existe pas")
        void getById_shouldReturn404WhenUnknown() throws Exception {
                when(transactionService.getById(99L)).thenThrow(new ResourceNotFoundException("Transaction", 99L));

                mockMvc.perform(get("/api/v1/transactions/99"))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.path").value("/api/v1/transactions/99"));
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid} : 200 et transaction")
        void getByReference_shouldReturn200() throws Exception {
                when(transactionService.getByReference(REFERENCE)).thenReturn(TRANSACTION);

                mockMvc.perform(get("/api/v1/transactions/reference/" + REFERENCE))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(100));
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid} : 404 si la référence est inconnue")
        void getByReference_shouldReturn404WhenUnknown() throws Exception {
                when(transactionService.getByReference(REFERENCE))
                                .thenThrow(new ResourceNotFoundException("Transaction (référence)", REFERENCE));

                mockMvc.perform(get("/api/v1/transactions/reference/" + REFERENCE))
                                .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid} : 400 si la valeur n'est pas un UUID")
        void getByReference_shouldReturn400WhenNotAUuid() throws Exception {
                mockMvc.perform(get("/api/v1/transactions/reference/pas-un-uuid"))
                                .andExpect(status().isBadRequest());

                verifyNoInteractions(transactionService);
        }

        // ==================================================================
        // PATCH /api/v1/transactions/{id} (modification du libellé)
        // ==================================================================

        @Test
        @DisplayName("PATCH /transactions/{id} : 200 et libellé mis à jour")
        void updateDescription_shouldReturn200() throws Exception {
                when(transactionService.updateDescription(any(Long.class), any(TransactionUpdateRequest.class)))
                                .thenReturn(TRANSACTION);

                mockMvc.perform(patch("/api/v1/transactions/100")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper
                                                .writeValueAsString(new TransactionUpdateRequest("Nouveau libellé"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(100));

                verify(transactionService).updateDescription(100L, new TransactionUpdateRequest("Nouveau libellé"));
        }

        @Test
        @DisplayName("PATCH /transactions/{id} : 400 si le libellé dépasse 255 caractères")
        void updateDescription_shouldReturn400WhenTooLong() throws Exception {
                mockMvc.perform(patch("/api/v1/transactions/100")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper
                                                .writeValueAsString(new TransactionUpdateRequest("x".repeat(256)))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.description").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("PATCH /transactions/{id} : 404 si la transaction n'existe pas")
        void updateDescription_shouldReturn404WhenUnknown() throws Exception {
                when(transactionService.updateDescription(any(Long.class), any(TransactionUpdateRequest.class)))
                                .thenThrow(new ResourceNotFoundException("Transaction", 99L));

                mockMvc.perform(patch("/api/v1/transactions/99")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new TransactionUpdateRequest("x"))))
                                .andExpect(status().isNotFound());
        }

        // ==================================================================
        // DELETE /api/v1/transactions/{id}
        // ==================================================================

        @Test
        @DisplayName("DELETE /transactions/{id} : 204 No Content, sans corps")
        void delete_shouldReturn204() throws Exception {
                mockMvc.perform(delete("/api/v1/transactions/100"))
                                .andExpect(status().isNoContent());

                verify(transactionService).delete(100L);
        }

        @Test
        @DisplayName("DELETE /transactions/{id} : 409 si la transaction est SUCCESS (immuable)")
        void delete_shouldReturn409WhenTransactionIsSuccessful() throws Exception {
                // delete() renvoie void : on utilise doThrow(...).when(...)
                doThrow(new BusinessRuleException("Une transaction aboutie (SUCCESS) est immuable"))
                                .when(transactionService).delete(100L);

                mockMvc.perform(delete("/api/v1/transactions/100"))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.status").value(409));
        }

        @Test
        @DisplayName("DELETE /transactions/{id} : 404 si la transaction n'existe pas")
        void delete_shouldReturn404WhenUnknown() throws Exception {
                doThrow(new ResourceNotFoundException("Transaction", 99L)).when(transactionService).delete(99L);

                mockMvc.perform(delete("/api/v1/transactions/99"))
                                .andExpect(status().isNotFound());
        }
}
