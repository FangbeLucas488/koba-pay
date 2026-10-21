package ci.architectesjuniors.koba_pay.wallet.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import ci.architectesjuniors.koba_pay.common.exception.GlobalExceptionHandler;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.wallet.controller.WalletController;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletBalanceResponse;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletOperationRequest;
import ci.architectesjuniors.koba_pay.wallet.dto.WalletResponse;
import ci.architectesjuniors.koba_pay.wallet.service.WalletService;

/**
 * Tests unitaires de {@link WalletController}.
 *
 * <h3>Principe (identique aux autres contrôleurs)</h3>
 * On simule des requêtes HTTP avec MockMvc, SANS serveur ni base de données.
 * Le {@link WalletService} est un mock : on lui dicte ses réponses, et on
 * vérifie que le contrôleur renvoie le bon code HTTP et le bon JSON.
 * La validation des montants (@Valid) est testée ici car c'est le contrôleur
 * qui la déclenche.
 *
 * <h3>Rappel sur les codes HTTP rencontrés</h3>
 * 200 OK, 201 Created (dépôt/retrait enregistré), 400 Bad Request (données
 * invalides), 404 Not Found (portefeuille inconnu), 422 Unprocessable Entity
 * (solde insuffisant).
 *
 * Lancer uniquement cette classe :
 * {@code ./mvnw test -Dtest=WalletControllerTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WalletController")
class WalletControllerTest {

        // Portefeuille de test : id 1, propriétaire 5, solde 2500 XOF
        private static final WalletResponse WALLET = new WalletResponse(
                        1L, 5L, new BigDecimal("2500"), "XOF", Instant.parse("2026-10-07T10:00:00Z"));

        // Transaction de test renvoyée après un dépôt (solde après = 3500)
        private static final TransactionResponse TRANSACTION = new TransactionResponse(
                100L, UUID.fromString("3f2b8c1e-5d4a-4e9b-8a7c-1d2e3f4a5b6c"), 1L,
                TransactionType.DEPOSIT, TransactionStatus.SUCCESS,
                new BigDecimal("1000"), new BigDecimal("3500"), "Dépôt",
                Instant.parse("2026-10-07T10:00:00Z"),
                null, null, null, null);

        @Mock
        private WalletService walletService;

        @InjectMocks
        private WalletController controller;

        private final ObjectMapper objectMapper = new ObjectMapper();
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(controller)
                                .setControllerAdvice(new GlobalExceptionHandler()) // traduit les exceptions en erreurs
                                                                                   // HTTP
                                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver()) // comprend
                                                                                                         // ?page=&size=
                                .build();
        }

        // Petit utilitaire : fabrique le JSON d'une opération {amount, description}.
        private String operationJson(BigDecimal amount, String description) throws Exception {
                return objectMapper.writeValueAsString(new WalletOperationRequest(amount, description));
        }

        // ==================================================================
        // GET /api/v1/wallets (liste)
        // ==================================================================

        @Test
        @DisplayName("GET /wallets : 200 et page de portefeuilles")
        void findAll_shouldReturnPage() throws Exception {
                when(walletService.findAll(any(Pageable.class)))
                                .thenReturn(new PageResponse<>(List.of(WALLET), 0, 20, 1, 1));

                mockMvc.perform(get("/api/v1/wallets"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].id").value(1))
                                .andExpect(jsonPath("$.totalElements").value(1));
        }

        // ==================================================================
        // GET /api/v1/wallets/{id} et /by-user/{userId}
        // ==================================================================

        @Test
        @DisplayName("GET /wallets/{id} : 200 avec solde, devise et propriétaire")
        void getById_shouldReturn200() throws Exception {
                when(walletService.getById(1L)).thenReturn(WALLET);

                mockMvc.perform(get("/api/v1/wallets/1"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(1))
                                .andExpect(jsonPath("$.userId").value(5))
                                .andExpect(jsonPath("$.balance").value(2500))
                                .andExpect(jsonPath("$.currency").value("XOF"));
        }

        @Test
        @DisplayName("GET /wallets/{id} : 404 si le portefeuille n'existe pas")
        void getById_shouldReturn404WhenUnknown() throws Exception {
                when(walletService.getById(99L)).thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(get("/api/v1/wallets/99"))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.message").value("Portefeuille introuvable (id=99)"))
                                .andExpect(jsonPath("$.path").value("/api/v1/wallets/99"));
        }

        @Test
        @DisplayName("GET /wallets/{id} : 400 si l'id n'est pas un nombre")
        void getById_shouldReturn400WhenIdIsNotANumber() throws Exception {
                mockMvc.perform(get("/api/v1/wallets/abc"))
                                .andExpect(status().isBadRequest());

                verifyNoInteractions(walletService);
        }

        @Test
        @DisplayName("GET /wallets/by-user/{userId} : 200 et portefeuille de l'utilisateur")
        void getByUserId_shouldReturn200() throws Exception {
                when(walletService.getByUserId(5L)).thenReturn(WALLET);

                mockMvc.perform(get("/api/v1/wallets/by-user/5"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(1))
                                .andExpect(jsonPath("$.userId").value(5));
        }

        @Test
        @DisplayName("GET /wallets/by-user/{userId} : 404 si l'utilisateur n'a pas de portefeuille")
        void getByUserId_shouldReturn404WhenNoWallet() throws Exception {
                when(walletService.getByUserId(99L)).thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(get("/api/v1/wallets/by-user/99"))
                                .andExpect(status().isNotFound());
        }

        // ==================================================================
        // GET /api/v1/wallets/{id}/balance
        // ==================================================================

        @Test
        @DisplayName("GET /wallets/{id}/balance : 200 avec le solde")
        void getBalance_shouldReturnBalance() throws Exception {
                when(walletService.getBalance(1L))
                                .thenReturn(new WalletBalanceResponse(1L, new BigDecimal("2500"), "XOF"));

                mockMvc.perform(get("/api/v1/wallets/1/balance"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.walletId").value(1))
                                .andExpect(jsonPath("$.balance").value(2500))
                                .andExpect(jsonPath("$.currency").value("XOF"));
        }

        @Test
        @DisplayName("GET /wallets/{id}/balance : 404 si le portefeuille n'existe pas")
        void getBalance_shouldReturn404WhenUnknown() throws Exception {
                when(walletService.getBalance(99L)).thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(get("/api/v1/wallets/99/balance"))
                                .andExpect(status().isNotFound());
        }

        // ==================================================================
        // GET /api/v1/wallets/{id}/transactions (historique)
        // ==================================================================

        @Test
        @DisplayName("GET /wallets/{id}/transactions : 200 et historique paginé")
        void getTransactions_shouldReturnHistory() throws Exception {
                when(walletService.getTransactions(any(Long.class), any(Pageable.class)))
                                .thenReturn(new PageResponse<>(List.of(TRANSACTION), 0, 20, 1, 1));

                mockMvc.perform(get("/api/v1/wallets/1/transactions"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].type").value("DEPOSIT"))
                                .andExpect(jsonPath("$.content[0].balanceAfter").value(3500));
        }

        @Test
        @DisplayName("GET /wallets/{id}/transactions?page=1&size=10 : transmet la pagination au service")
        void getTransactions_shouldForwardPagination() throws Exception {
                ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
                when(walletService.getTransactions(any(Long.class), captor.capture()))
                                .thenReturn(new PageResponse<>(List.of(), 1, 10, 0, 0));

                mockMvc.perform(get("/api/v1/wallets/1/transactions?page=1&size=10"))
                                .andExpect(status().isOk());

                assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
                assertThat(captor.getValue().getPageSize()).isEqualTo(10);
        }

        @Test
        @DisplayName("GET /wallets/{id}/transactions : 404 si le portefeuille n'existe pas")
        void getTransactions_shouldReturn404WhenUnknown() throws Exception {
                when(walletService.getTransactions(any(Long.class), any(Pageable.class)))
                                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(get("/api/v1/wallets/99/transactions"))
                                .andExpect(status().isNotFound());
        }

        // ==================================================================
        // POST /api/v1/wallets/{id}/deposit (dépôt)
        // ==================================================================

        @Test
        @DisplayName("POST /wallets/{id}/deposit : 201 et transaction créée")
        void deposit_shouldReturn201() throws Exception {
                when(walletService.deposit(any(Long.class), any(WalletOperationRequest.class))).thenReturn(TRANSACTION);

                mockMvc.perform(post("/api/v1/wallets/1/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("1000"), "Dépôt")))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                                .andExpect(jsonPath("$.status").value("SUCCESS"))
                                .andExpect(jsonPath("$.balanceAfter").value(3500));
        }

        @Test
        @DisplayName("POST /wallets/{id}/deposit : transmet l'id du portefeuille et le montant au service")
        void deposit_shouldPassIdAndRequestToService() throws Exception {
                when(walletService.deposit(any(Long.class), any(WalletOperationRequest.class))).thenReturn(TRANSACTION);

                mockMvc.perform(post("/api/v1/wallets/1/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("1000"), "Dépôt")))
                                .andExpect(status().isCreated());

                ArgumentCaptor<WalletOperationRequest> captor = ArgumentCaptor.forClass(WalletOperationRequest.class);
                org.mockito.Mockito.verify(walletService).deposit(org.mockito.ArgumentMatchers.eq(1L),
                                captor.capture());
                assertThat(captor.getValue().amount()).isEqualByComparingTo("1000");
                assertThat(captor.getValue().description()).isEqualTo("Dépôt");
        }

        /**
         * Test paramétré : exécuté une fois par montant invalide.
         * On vérifie que le contrôleur refuse ces montants AVANT d'appeler le service.
         */
        @ParameterizedTest(name = "montant invalide : {0}")
        @ValueSource(strings = { "0", "-500", "100.5", "0.99" })
        void deposit_shouldReturn400ForInvalidAmounts(String amount) throws Exception {
                // On écrit le JSON à la main pour contrôler exactement la valeur envoyée.
                mockMvc.perform(post("/api/v1/wallets/1/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"amount\": " + amount + "}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                verifyNoInteractions(walletService);
        }

        @Test
        @DisplayName("POST /wallets/{id}/deposit : 400 si le montant est absent")
        void deposit_shouldReturn400WhenAmountIsMissing() throws Exception {
                mockMvc.perform(post("/api/v1/wallets/1/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                verifyNoInteractions(walletService);
        }

        @Test
        @DisplayName("POST /wallets/{id}/deposit : 400 si le libellé dépasse 255 caractères")
        void deposit_shouldReturn400WhenDescriptionIsTooLong() throws Exception {
                mockMvc.perform(post("/api/v1/wallets/1/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("1000"), "x".repeat(256))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.description").exists());
        }

        @Test
        @DisplayName("POST /wallets/{id}/deposit : 404 si le portefeuille n'existe pas")
        void deposit_shouldReturn404WhenWalletIsUnknown() throws Exception {
                when(walletService.deposit(any(Long.class), any(WalletOperationRequest.class)))
                                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(post("/api/v1/wallets/99/deposit")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("1000"), null)))
                                .andExpect(status().isNotFound());
        }

        // ==================================================================
        // POST /api/v1/wallets/{id}/withdraw (retrait)
        // ==================================================================

        @Test
        @DisplayName("POST /wallets/{id}/withdraw : 201 et transaction créée")
        void withdraw_shouldReturn201() throws Exception {
                when(walletService.withdraw(any(Long.class), any(WalletOperationRequest.class)))
                                .thenReturn(TRANSACTION);

                mockMvc.perform(post("/api/v1/wallets/1/withdraw")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("500"), null)))
                                .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("POST /wallets/{id}/withdraw : 400 si le montant est négatif")
        void withdraw_shouldReturn400WhenAmountIsNegative() throws Exception {
                mockMvc.perform(post("/api/v1/wallets/1/withdraw")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("-100"), null)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.fieldErrors.amount").exists());

                verifyNoInteractions(walletService);
        }

        @Test
        @DisplayName("POST /wallets/{id}/withdraw : 422 si le solde est insuffisant")
        void withdraw_shouldReturn422WhenBalanceIsInsufficient() throws Exception {
                when(walletService.withdraw(any(Long.class), any(WalletOperationRequest.class)))
                                .thenThrow(new InsufficientBalanceException(new BigDecimal("100"),
                                                new BigDecimal("500")));

                mockMvc.perform(post("/api/v1/wallets/1/withdraw")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("500"), null)))
                                .andExpect(status().isUnprocessableEntity()) // HTTP 422
                                .andExpect(jsonPath("$.status").value(422))
                                .andExpect(jsonPath("$.message").value(containsString("Solde insuffisant")));
        }

        @Test
        @DisplayName("POST /wallets/{id}/withdraw : 404 si le portefeuille n'existe pas")
        void withdraw_shouldReturn404WhenWalletIsUnknown() throws Exception {
                when(walletService.withdraw(any(Long.class), any(WalletOperationRequest.class)))
                                .thenThrow(new ResourceNotFoundException("Portefeuille", 99L));

                mockMvc.perform(post("/api/v1/wallets/99/withdraw")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(operationJson(new BigDecimal("500"), null)))
                                .andExpect(status().isNotFound());
        }
}
