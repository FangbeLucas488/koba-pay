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
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCreateRequest;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionUpdateRequest;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transaction.service.TransactionService;

/**
 * Unit tests for {@link TransactionController}.
 *
 * <h3>Principle (same as the other controllers)</h3>
 * MockMvc simulates HTTP requests in memory, with no server and no database.
 * The {@link TransactionService} is a mock: we dictate its answers and check
 * that the controller returns the right HTTP status and the right JSON, and
 * that it rejects invalid input BEFORE calling the service.
 *
 * <h3>Note about security</h3>
 * We use {@code standaloneSetup}, so Spring Security is NOT loaded here:
 * the {@code @PreAuthorize} rules (ADMIN / owner) are not exercised by this
 * class. They must be covered by a separate security test.
 *
 * <h3>HTTP status codes covered</h3>
 * 200 OK, 201 Created, 204 No Content (deletion), 400 Bad Request (invalid
 * input), 404 Not Found, 409 Conflict (business rule), 422 Unprocessable
 * Entity (insufficient balance).
 *
 * Run only this class:
 * {@code ./mvnw test -Dtest=TransactionControllerTest}
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionController")
class TransactionControllerTest {

        private static final String TRANSACTIONS_URL = "/api/v1/transactions";

        // Fixed public reference so we can find it in URLs and in the JSON.
        private static final UUID TRANSACTION_REFERENCE = UUID.fromString("3f2b8c1e-5d4a-4e9b-8a7c-1d2e3f4a5b6c");

        // Sample transaction: deposit of 1000 XOF, balance after = 3500
        private static final TransactionResponse SAMPLE_TRANSACTION = new TransactionResponse(
                100L, TRANSACTION_REFERENCE, 1L, TransactionType.DEPOSIT, TransactionStatus.SUCCESS,
                new BigDecimal("1000"), new BigDecimal("3500"), "Deposit",
                Instant.parse("2026-10-07T10:00:00Z"),
                null,   // transferReference
                null,   // counterparty
                null,   // reversedAt
                null);  // reversalOfTransferReference
        @Mock
        private TransactionService transactionService;

        @InjectMocks
        private TransactionController transactionController;

        private final ObjectMapper objectMapper = new ObjectMapper();
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(transactionController)
                        // translates exceptions into HTTP error responses
                        .setControllerAdvice(new GlobalExceptionHandler())
                        // understands ?page=&size=&sort=
                        .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                        .build();
        }

        // Helper: JSON body of a "create transaction" request on wallet 1.
        private String buildCreateRequestJson(TransactionType type, BigDecimal amount) throws Exception {
                return objectMapper.writeValueAsString(new TransactionCreateRequest(1L, type, amount, "Deposit"));
        }

        // Helper: empty page returned by the mocked service.
        private PageResponse<TransactionResponse> emptyPage() {
                return new PageResponse<>(List.of(), 0, 20, 0, 0);
        }

        // ==================================================================
        // POST /api/v1/transactions (create)
        // ==================================================================

        @Test
        @DisplayName("POST /transactions: 201 Created, Location header and JSON body")
        void create_withValidRequest_shouldReturn201WithLocationHeader() throws Exception {
                // GIVEN
                when(transactionService.create(any(TransactionCreateRequest.class))).thenReturn(SAMPLE_TRANSACTION);

                // WHEN / THEN
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.DEPOSIT, new BigDecimal("1000"))))
                        .andExpect(status().isCreated())
                        .andExpect(header().string("Location", "http://localhost/api/v1/transactions/100"))
                        .andExpect(jsonPath("$.id").value(100))
                        .andExpect(jsonPath("$.reference").value(TRANSACTION_REFERENCE.toString()))
                        .andExpect(jsonPath("$.type").value("DEPOSIT"))
                        .andExpect(jsonPath("$.status").value("SUCCESS"))
                        .andExpect(jsonPath("$.balanceAfter").value(3500));
        }

        @Test
        @DisplayName("POST /transactions: forwards the received data to the service")
        void create_withValidRequest_shouldForwardRequestToService() throws Exception {
                // GIVEN
                when(transactionService.create(any(TransactionCreateRequest.class))).thenReturn(SAMPLE_TRANSACTION);

                // WHEN
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.WITHDRAWAL, new BigDecimal("250"))))
                        .andExpect(status().isCreated());

                // THEN: capture what the service really received
                ArgumentCaptor<TransactionCreateRequest> requestCaptor = ArgumentCaptor
                        .forClass(TransactionCreateRequest.class);
                verify(transactionService).create(requestCaptor.capture());
                assertThat(requestCaptor.getValue().walletId()).isEqualTo(1L);
                assertThat(requestCaptor.getValue().type()).isEqualTo(TransactionType.WITHDRAWAL);
                assertThat(requestCaptor.getValue().amount()).isEqualByComparingTo("250");
        }

        @Test
        @DisplayName("POST /transactions: 400 when the type is missing")
        void create_withMissingType_shouldReturn400() throws Exception {
                // type = null => the field is sent as null in the JSON
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(null, new BigDecimal("1000"))))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.type").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions: 400 when the type is unknown (e.g. TRANSFER)")
        void create_withUnknownType_shouldReturn400() throws Exception {
                // Hand-written JSON: "TRANSFER" does not exist in the TransactionType enum.
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"walletId\":1,\"type\":\"TRANSFER\",\"amount\":1000}"))
                        .andExpect(status().isBadRequest());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions: 400 when the wallet id is missing")
        void create_withMissingWalletId_shouldReturn400() throws Exception {
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"type\":\"DEPOSIT\",\"amount\":1000}"))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.walletId").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions: 400 when the amount is negative, zero or has decimals")
        void create_withInvalidAmount_shouldReturn400() throws Exception {
                // Negative amount
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.DEPOSIT, new BigDecimal("-10"))))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.amount").exists());

                // Zero amount
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.DEPOSIT, BigDecimal.ZERO)))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.amount").exists());

                // Amount with decimals: the XOF has no cents
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"walletId\":1,\"type\":\"DEPOSIT\",\"amount\":10.5}"))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.amount").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("POST /transactions: 404 when the wallet does not exist")
        void create_withUnknownWallet_shouldReturn404() throws Exception {
                // GIVEN
                when(transactionService.create(any(TransactionCreateRequest.class)))
                        .thenThrow(new ResourceNotFoundException("Portefeuille", 1L));

                // WHEN / THEN
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.DEPOSIT, new BigDecimal("1000"))))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.message").value("Portefeuille introuvable (id=1)"));
        }

        @Test
        @DisplayName("POST /transactions: 422 when the balance is insufficient for a withdrawal")
        void create_withInsufficientBalance_shouldReturn422() throws Exception {
                // GIVEN: balance 100, requested 1000
                when(transactionService.create(any(TransactionCreateRequest.class)))
                        .thenThrow(new InsufficientBalanceException(new BigDecimal("100"), new BigDecimal("1000")));

                // WHEN / THEN
                mockMvc.perform(post(TRANSACTIONS_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(buildCreateRequestJson(TransactionType.WITHDRAWAL, new BigDecimal("1000"))))
                        .andExpect(status().isUnprocessableEntity())
                        .andExpect(jsonPath("$.status").value(422));
        }

        // ==================================================================
        // GET /api/v1/transactions (paginated list with filters)
        // ==================================================================

        @Test
        @DisplayName("GET /transactions: 200 and a page of transactions")
        void findAll_withoutParameters_shouldReturn200WithPage() throws Exception {
                // GIVEN
                when(transactionService.findAll(any(), any(), any(Pageable.class)))
                        .thenReturn(new PageResponse<>(List.of(SAMPLE_TRANSACTION), 0, 20, 1, 1));

                // WHEN / THEN
                mockMvc.perform(get(TRANSACTIONS_URL))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.content[0].id").value(100))
                        .andExpect(jsonPath("$.totalElements").value(1));
        }

        @Test
        @DisplayName("GET /transactions: default sort = newest first (createdAt DESC), 20 per page")
        void findAll_withoutParameters_shouldApplyDefaultSortAndPageSize() throws Exception {
                // GIVEN
                ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
                when(transactionService.findAll(any(), any(), pageableCaptor.capture())).thenReturn(emptyPage());

                // WHEN
                mockMvc.perform(get(TRANSACTIONS_URL)).andExpect(status().isOk());

                // THEN
                Pageable receivedPageable = pageableCaptor.getValue();
                assertThat(receivedPageable.getPageSize()).isEqualTo(20);
                assertThat(receivedPageable.getSort().getOrderFor("createdAt")).isNotNull();
                assertThat(receivedPageable.getSort().getOrderFor("createdAt").getDirection())
                        .isEqualTo(Sort.Direction.DESC);
        }

        @Test
        @DisplayName("GET /transactions: without filters, the service receives a null search and a null type")
        void findAll_withoutFilters_shouldPassNullSearchAndNullType() throws Exception {
                // GIVEN
                ArgumentCaptor<String> searchCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<TransactionType> typeCaptor = ArgumentCaptor.forClass(TransactionType.class);
                when(transactionService.findAll(searchCaptor.capture(), typeCaptor.capture(), any(Pageable.class)))
                        .thenReturn(emptyPage());

                // WHEN
                mockMvc.perform(get(TRANSACTIONS_URL)).andExpect(status().isOk());

                // THEN
                assertThat(searchCaptor.getValue()).isNull();
                assertThat(typeCaptor.getValue()).isNull();
        }

        @Test
        @DisplayName("GET /transactions?search=&type=: forwards both filters to the service")
        void findAll_withSearchAndTypeFilters_shouldForwardFiltersToService() throws Exception {
                // GIVEN
                ArgumentCaptor<String> searchCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<TransactionType> typeCaptor = ArgumentCaptor.forClass(TransactionType.class);
                when(transactionService.findAll(searchCaptor.capture(), typeCaptor.capture(), any(Pageable.class)))
                        .thenReturn(emptyPage());

                // WHEN
                mockMvc.perform(get(TRANSACTIONS_URL)
                                .param("search", "john")
                                .param("type", "WITHDRAWAL"))
                        .andExpect(status().isOk());

                // THEN
                assertThat(searchCaptor.getValue()).isEqualTo("john");
                assertThat(typeCaptor.getValue()).isEqualTo(TransactionType.WITHDRAWAL);
        }

        @Test
        @DisplayName("GET /transactions?type=TRANSFER: 400 when the type filter is unknown")
        void findAll_withUnknownTypeFilter_shouldReturn400() throws Exception {
                mockMvc.perform(get(TRANSACTIONS_URL).param("type", "TRANSFER"))
                        .andExpect(status().isBadRequest());

                verifyNoInteractions(transactionService);
        }

        // ==================================================================
        // GET /api/v1/transactions/{id} and /reference/{reference}
        // ==================================================================

        @Test
        @DisplayName("GET /transactions/{id}: 200 and the transaction")
        void getById_withExistingTransaction_shouldReturn200() throws Exception {
                // GIVEN
                when(transactionService.getById(100L)).thenReturn(SAMPLE_TRANSACTION);

                // WHEN / THEN
                mockMvc.perform(get(TRANSACTIONS_URL + "/100"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.type").value("DEPOSIT"))
                        .andExpect(jsonPath("$.walletId").value(1));
        }

        @Test
        @DisplayName("GET /transactions/{id}: 404 when the transaction does not exist")
        void getById_withUnknownTransaction_shouldReturn404() throws Exception {
                // GIVEN
                when(transactionService.getById(99L)).thenThrow(new ResourceNotFoundException("Transaction", 99L));

                // WHEN / THEN
                mockMvc.perform(get(TRANSACTIONS_URL + "/99"))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.path").value("/api/v1/transactions/99"));
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid}: 200 and the transaction")
        void getByReference_withExistingReference_shouldReturn200() throws Exception {
                // GIVEN
                when(transactionService.getByReference(TRANSACTION_REFERENCE)).thenReturn(SAMPLE_TRANSACTION);

                // WHEN / THEN
                mockMvc.perform(get(TRANSACTIONS_URL + "/reference/" + TRANSACTION_REFERENCE))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.id").value(100));
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid}: 404 when the reference is unknown")
        void getByReference_withUnknownReference_shouldReturn404() throws Exception {
                // GIVEN
                when(transactionService.getByReference(TRANSACTION_REFERENCE))
                        .thenThrow(new ResourceNotFoundException("Transaction (référence)", TRANSACTION_REFERENCE));

                // WHEN / THEN
                mockMvc.perform(get(TRANSACTIONS_URL + "/reference/" + TRANSACTION_REFERENCE))
                        .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("GET /transactions/reference/{uuid}: 400 when the value is not a UUID")
        void getByReference_withInvalidUuid_shouldReturn400() throws Exception {
                mockMvc.perform(get(TRANSACTIONS_URL + "/reference/not-a-uuid"))
                        .andExpect(status().isBadRequest());

                verifyNoInteractions(transactionService);
        }

        // ==================================================================
        // PATCH /api/v1/transactions/{id} (update the description)
        // ==================================================================

        @Test
        @DisplayName("PATCH /transactions/{id}: 200 and updated description")
        void updateDescription_withValidRequest_shouldReturn200() throws Exception {
                // GIVEN
                when(transactionService.updateDescription(any(Long.class), any(TransactionUpdateRequest.class)))
                        .thenReturn(SAMPLE_TRANSACTION);

                // WHEN
                mockMvc.perform(patch(TRANSACTIONS_URL + "/100")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new TransactionUpdateRequest("New description"))))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.id").value(100));

                // THEN
                verify(transactionService).updateDescription(100L, new TransactionUpdateRequest("New description"));
        }

        @Test
        @DisplayName("PATCH /transactions/{id}: 400 when the description exceeds 255 characters")
        void updateDescription_withTooLongDescription_shouldReturn400() throws Exception {
                mockMvc.perform(patch(TRANSACTIONS_URL + "/100")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new TransactionUpdateRequest("x".repeat(256)))))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.fieldErrors.description").exists());

                verifyNoInteractions(transactionService);
        }

        @Test
        @DisplayName("PATCH /transactions/{id}: 404 when the transaction does not exist")
        void updateDescription_withUnknownTransaction_shouldReturn404() throws Exception {
                // GIVEN
                when(transactionService.updateDescription(any(Long.class), any(TransactionUpdateRequest.class)))
                        .thenThrow(new ResourceNotFoundException("Transaction", 99L));

                // WHEN / THEN
                mockMvc.perform(patch(TRANSACTIONS_URL + "/99")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new TransactionUpdateRequest("any description"))))
                        .andExpect(status().isNotFound());
        }

        // ==================================================================
        // DELETE /api/v1/transactions/{id}
        // ==================================================================

        @Test
        @DisplayName("DELETE /transactions/{id}: 204 No Content, empty body")
        void delete_withDeletableTransaction_shouldReturn204() throws Exception {
                mockMvc.perform(delete(TRANSACTIONS_URL + "/100"))
                        .andExpect(status().isNoContent());

                verify(transactionService).delete(100L);
        }

        @Test
        @DisplayName("DELETE /transactions/{id}: 409 when the transaction is SUCCESS (immutable)")
        void delete_withSuccessfulTransaction_shouldReturn409() throws Exception {
                // GIVEN: delete() returns void, so we use doThrow(...).when(...)
                doThrow(new BusinessRuleException("Une transaction aboutie (SUCCESS) est immuable"))
                        .when(transactionService).delete(100L);

                // WHEN / THEN
                mockMvc.perform(delete(TRANSACTIONS_URL + "/100"))
                        .andExpect(status().isConflict())
                        .andExpect(jsonPath("$.status").value(409));
        }

        @Test
        @DisplayName("DELETE /transactions/{id}: 404 when the transaction does not exist")
        void delete_withUnknownTransaction_shouldReturn404() throws Exception {
                // GIVEN
                doThrow(new ResourceNotFoundException("Transaction", 99L)).when(transactionService).delete(99L);

                // WHEN / THEN
                mockMvc.perform(delete(TRANSACTIONS_URL + "/99"))
                        .andExpect(status().isNotFound());
        }
}