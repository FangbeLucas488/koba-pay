package ci.architectesjuniors.koba_pay.transfer.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Spring Boot 4 package
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ci.architectesjuniors.koba_pay.common.exception.BusinessRuleException;
import ci.architectesjuniors.koba_pay.common.exception.InsufficientBalanceException;
import ci.architectesjuniors.koba_pay.common.exception.ResourceNotFoundException;
import ci.architectesjuniors.koba_pay.transaction.dto.TransactionResponse;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionStatus;
import ci.architectesjuniors.koba_pay.transaction.entity.TransactionType;
import ci.architectesjuniors.koba_pay.transfer.service.TransferReversalService;

/**
 * HTTP contract of {@code POST /api/v1/transfers/{transferReference}/reversal}.
 * The business rules themselves are covered by {@code TransferReversalServiceImplTest}.
 */
@WebMvcTest(TransferReversalController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("POST /api/v1/transfers/{reference}/reversal")
class TransferReversalControllerTest {

    private static final UUID TRANSFER_REFERENCE = UUID.randomUUID();
    private static final String REVERSAL_URL = "/api/v1/transfers/{transferReference}/reversal";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferReversalService transferReversalService;

    @Test
    @DisplayName("returns 201 with the refund transaction and its Location header")
    void reverse_success_returnsCreated() throws Exception {
        when(transferReversalService.reverse(TRANSFER_REFERENCE)).thenReturn(refundResponse());

        mockMvc.perform(post(REVERSAL_URL, TRANSFER_REFERENCE).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/transactions/202")))
                .andExpect(jsonPath("$.id").value(202))
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.reversalOfTransferReference").value(TRANSFER_REFERENCE.toString()));
    }

    @Test
    @DisplayName("returns 404 when the transfer does not exist")
    void reverse_unknownTransfer_returnsNotFound() throws Exception {
        when(transferReversalService.reverse(TRANSFER_REFERENCE))
                .thenThrow(new ResourceNotFoundException("Transfert", TRANSFER_REFERENCE));

        mockMvc.perform(post(REVERSAL_URL, TRANSFER_REFERENCE).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("returns 409 when a business rule forbids the reversal (already reversed, not the last transaction)")
    void reverse_businessRuleViolation_returnsConflict() throws Exception {
        when(transferReversalService.reverse(TRANSFER_REFERENCE))
                .thenThrow(new BusinessRuleException("Ce transfert a déjà été annulé"));

        mockMvc.perform(post(REVERSAL_URL, TRANSFER_REFERENCE).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("returns 422 when the recipient no longer has the money")
    void reverse_recipientBalanceTooLow_returnsUnprocessableContent() throws Exception {
        when(transferReversalService.reverse(TRANSFER_REFERENCE))
                .thenThrow(new InsufficientBalanceException(BigDecimal.ZERO, new BigDecimal("5000")));

        mockMvc.perform(post(REVERSAL_URL, TRANSFER_REFERENCE).with(csrf()))
                .andExpect(status().isUnprocessableContent());
    }

    private static TransactionResponse refundResponse() {
        return new TransactionResponse(202L, UUID.randomUUID(), 10L, TransactionType.DEPOSIT,
                TransactionStatus.SUCCESS, new BigDecimal("5000"), new BigDecimal("50000"),
                "Annulation de transfert", Instant.now(),
                UUID.randomUUID(),   // transferReference
                null,                // counterparty
                null,                // reversedAt
                TRANSFER_REFERENCE); // reversalOfTransferReference
    }
}