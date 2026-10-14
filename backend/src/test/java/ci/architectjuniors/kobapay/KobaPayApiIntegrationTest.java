package ci.architectjuniors.kobapay;

import ci.architectjuniors.kobapay.transaction.repository.WalletTransactionRepository;
import ci.architectjuniors.kobapay.user.repository.UserRepository;
import ci.architectjuniors.kobapay.wallet.repository.WalletRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.Map;

/** Vérifie les parcours HTTP complets et la cohérence des ressources persistées. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KobaPayApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private WalletTransactionRepository transactionRepository;
    @Autowired
    private WalletRepository walletRepository;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void clearDatabase() {
        transactionRepository.deleteAll();
        walletRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void registrationCreatesCanonicalProfileAndWallet() throws Exception {
        JsonNode created = register("07 12 34 56 78");
        mockMvc.perform(get("/api/v1/users/" + created.get("userId").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("+2250712345678"));
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.currency").value("XOF"));
    }

    @Test
    void duplicateCanonicalPhoneReturnsConflict() throws Exception {
        register("07 12 34 56 78");
        mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content(userJson("+2250712345678")))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidUserDataReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\" \",\"lastName\":\"Kone\",\"phoneNumber\":\"0212345678\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownResourcesReturnNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/users/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/wallets/00000000-0000-0000-0000-000000000002"))
                .andExpect(status().isNotFound());
    }

    @Test
    void depositAndWithdrawalUpdateBalanceAndCreateHistory() throws Exception {
        JsonNode created = register("05 12 34 56 78");
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(10000));
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("3000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceBefore").value(10000))
                .andExpect(jsonPath("$.balanceAfter").value(7000));
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(7000));
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
    }

    @Test
    void insufficientFundsReturnsUnprocessableAndLeavesStateUnchanged() throws Exception {
        JsonNode created = register("01 12 34 56 78");
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1000")))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(jsonPath("$.balance").value(0));
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void fullWithdrawalToZeroThenAnotherWithdrawalIsRejected() throws Exception {
        JsonNode created = register("07 22 34 56 78");
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(0));
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1")))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(jsonPath("$.balance").value(0));
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void rejectsInvalidMoneyAmounts() throws Exception {
        JsonNode created = register("01 22 34 56 78");
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("0")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1.5")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    private JsonNode register(String phoneNumber) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content(userJson(phoneNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String userJson(String phoneNumber) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "firstName", "Awa",
                "lastName", "Kone",
                "phoneNumber", phoneNumber,
                "email", "awa@example.ci"
        ));
    }

    private String moneyJson(String amount) {
        return "{\"amount\":" + amount + ",\"description\":\"integration test\"}";
    }
}
