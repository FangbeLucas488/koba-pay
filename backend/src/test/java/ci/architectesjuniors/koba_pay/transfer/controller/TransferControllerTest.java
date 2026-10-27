package ci.architectesjuniors.koba_pay.transfer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.common.security.AuthUser;
import ci.architectesjuniors.koba_pay.common.web.MockMvcFactory;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionCounterparty;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transfer.dto.TransferRequest;
import ci.architectesjuniors.koba_pay.transfer.service.TransferService;
import ci.architectesjuniors.koba_pay.user.entity.Role;

/**
 * Controller-only tests for {@link TransferController} ({@code POST /api/v1/transfers}).
 *
 * <p>The {@link TransferService} is a mock. The important controller rule: the SENDER is always the
 * authenticated user, never something read from the request body.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransferController")
class TransferControllerTest {

    private static final String TRANSFERS_URL = "/api/v1/transfers";
    private static final AuthUser SENDER = new AuthUser(7L, Role.USER);
    private static final String VALID_BODY = "{\"recipientPhoneNumber\":\"0702222222\",\"amount\":5000}";

    private static final TransactionResponse SENDER_TRANSACTION = new TransactionResponse(
            100L, UUID.randomUUID(), 10L, TransactionType.WITHDRAWAL, TransactionStatus.SUCCESS,
            new BigDecimal("5000"), new BigDecimal("45000"), null, Instant.parse("2026-10-07T10:00:00Z"),
            UUID.randomUUID(), new TransactionCounterparty(2L, "Traoré", "Moussa", "+2250702222222"),
            null, null);

    @Mock
    private TransferService transferService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcFactory.standalone(new TransferController(transferService), SENDER);
    }

    @Test
    @DisplayName("201 with the sender-side JSON transaction and a Location header")
    void transfer_returns201WithLocationAndJsonBody() throws Exception {
        when(transferService.transfer(eq(7L), any(TransferRequest.class))).thenReturn(SENDER_TRANSACTION);

        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location", "http://localhost/api/v1/transactions/100"))
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.amount").value(5000))
                .andExpect(jsonPath("$.counterparty.lastName").value("Traoré"))
                .andExpect(jsonPath("$.counterparty.phoneNumber").value("+2250702222222"))
                .andExpect(jsonPath("$.counterparty.email").doesNotExist());
    }

    @Test
    @DisplayName("the service receives the authenticated user as sender, plus the recipient phone and amount from the body")
    void transfer_usesAuthenticatedUserAsSender() throws Exception {
        when(transferService.transfer(eq(7L), any(TransferRequest.class))).thenReturn(SENDER_TRANSACTION);

        // TransferRequest has no sender field: the sender can only come from the authenticated user.
        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());

        ArgumentCaptor<TransferRequest> captor = ArgumentCaptor.forClass(TransferRequest.class);
        verify(transferService).transfer(eq(SENDER.id()), captor.capture());
        assertThat(captor.getValue().recipientPhoneNumber()).isEqualTo("0702222222");
        assertThat(captor.getValue().amount()).isEqualByComparingTo("5000");
    }

    @ParameterizedTest(name = "transfer body {0} gives 400")
    @ValueSource(strings = {
            "{\"amount\":5000}",
            "{\"recipientPhoneNumber\":\"0702222222\"}",
            "{\"recipientPhoneNumber\":\"0102\",\"amount\":5000}",
            "{\"recipientPhoneNumber\":\"0202222222\",\"amount\":5000}",
            "{\"recipientPhoneNumber\":\"0702222222\",\"amount\":0}",
            "{\"recipientPhoneNumber\":\"0702222222\",\"amount\":-100}",
            "{\"recipientPhoneNumber\":\"0702222222\",\"amount\":12.5}"
    })
    @DisplayName("invalid phone number or amount gives 400 with field errors, and the service is never called")
    void transfer_invalidBody_returns400(String body) throws Exception {
        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());

        verifyNoInteractions(transferService);
    }

    @Test
    @DisplayName("missing or malformed body gives 400, and the service is never called")
    void transfer_unreadableBody_returns400() throws Exception {
        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transferService);
    }

    @Test
    @DisplayName("unknown recipient or transfer to oneself gives 409 with the service message")
    void transfer_businessRuleViolation_returns409() throws Exception {
        when(transferService.transfer(eq(7L), any(TransferRequest.class)))
                .thenThrow(new BusinessRuleException("Aucun compte KobaPay ne correspond à ce numéro"));

        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Aucun compte KobaPay ne correspond à ce numéro"));
    }

    @Test
    @DisplayName("insufficient balance gives 422")
    void transfer_insufficientBalance_returns422() throws Exception {
        when(transferService.transfer(eq(7L), any(TransferRequest.class)))
                .thenThrow(new InsufficientBalanceException(new BigDecimal("1000"), new BigDecimal("5000")));

        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    @DisplayName("missing wallet gives 404")
    void transfer_walletNotFound_returns404() throws Exception {
        when(transferService.transfer(eq(7L), any(TransferRequest.class)))
                .thenThrow(new ResourceNotFoundException("Portefeuille de l'utilisateur", 7L));

        mockMvc.perform(post(TRANSFERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Portefeuille de l'utilisateur introuvable (id=7)"));
    }
}
