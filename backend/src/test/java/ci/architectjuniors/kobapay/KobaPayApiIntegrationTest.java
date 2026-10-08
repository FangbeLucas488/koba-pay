// Verifies the user, wallet, and ledger API contract against a real Spring application context.
package ci.architectjuniors.kobapay;

// Imports the repositories used to clear persisted test data.
import ci.architectjuniors.kobapay.transaction.repository.WalletTransactionRepository;
import ci.architectjuniors.kobapay.user.repository.UserRepository;
import ci.architectjuniors.kobapay.wallet.repository.WalletRepository;
// Parses stable JSON response fields in HTTP assertions.
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
// Provides JUnit lifecycle and test annotations.
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
// Boots all modules with the isolated test profile.
import org.springframework.boot.test.context.SpringBootTest;
// Sends requests through Spring MVC without opening a network port.
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
// Supplies JSON content types and HTTP request builders.
import static org.springframework.http.MediaType.APPLICATION_JSON;
// Builds REST endpoint requests for MockMvc.
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
// Asserts HTTP statuses and JSON fields.
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
// Builds test request maps.
import java.util.Map;

/** Exercises registration atomicity, validation, wallet balances, and ledger history. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KobaPayApiIntegrationTest {
    // Sends requests through the actual controller and exception advice.
    @Autowired
    private MockMvc mockMvc;
    // Parses registration responses for generated resource identifiers.
    @Autowired
    private ObjectMapper objectMapper;
    // Clears ledger rows before each isolated scenario.
    @Autowired
    private WalletTransactionRepository transactionRepository;
    // Clears wallet rows before each isolated scenario.
    @Autowired
    private WalletRepository walletRepository;
    // Clears user rows before each isolated scenario.
    @Autowired
    private UserRepository userRepository;

    /** Removes previous test data in foreign-key-safe order. */
    @BeforeEach
    void clearDatabase() {
        // Deletes ledger rows before their wallet owners.
        transactionRepository.deleteAll();
        // Deletes wallet rows before their user owners.
        walletRepository.deleteAll();
        // Deletes registered profile rows last.
        userRepository.deleteAll();
    }

    /** Creates a profile and verifies its normalized response and automatic zero-XOF wallet. */
    @Test
    void registrationCreatesCanonicalProfileAndWallet() throws Exception {
        // Registers a formatted local number and reads the generated resource identifiers.
        JsonNode created = register("07 12 34 56 78");
        // Retrieves the user profile as a DTO with canonical phone representation.
        mockMvc.perform(get("/api/v1/users/" + created.get("userId").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("+2250712345678"));
        // Retrieves the automatically provisioned wallet.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.currency").value("XOF"));
    }

    /** Rejects an equivalent phone number after normalizing both forms. */
    @Test
    void duplicateCanonicalPhoneReturnsConflict() throws Exception {
        // Creates the first profile using a national display format.
        register("07 12 34 56 78");
        // Reuses its number in an international format and expects HTTP 409.
        mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content(userJson("+2250712345678")))
                .andExpect(status().isConflict());
    }

    /** Rejects invalid profile fields and unsupported mobile numbers with HTTP 400. */
    @Test
    void invalidUserDataReturnsBadRequest() throws Exception {
        // Supplies a blank first name and unsupported number to the validated endpoint.
        mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\" \",\"lastName\":\"Kone\",\"phoneNumber\":\"0212345678\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest());
    }

    /** Returns HTTP 404 when a requested profile or wallet does not exist. */
    @Test
    void unknownResourcesReturnNotFound() throws Exception {
        // Requests a valid but absent UUID profile.
        mockMvc.perform(get("/api/v1/users/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isNotFound());
        // Requests a valid but absent UUID wallet.
        mockMvc.perform(get("/api/v1/wallets/00000000-0000-0000-0000-000000000002"))
                .andExpect(status().isNotFound());
    }

    /** Applies the required deposit and withdrawal arithmetic and checks newest-first history. */
    @Test
    void depositAndWithdrawalUpdateBalanceAndCreateHistory() throws Exception {
        // Creates the zero-balance wallet used in the arithmetic sequence.
        JsonNode created = register("05 12 34 56 78");
        // Deposits ten thousand XOF and checks the recorded post-operation balance.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(10000));
        // Withdraws three thousand XOF from the persisted balance.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("3000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceBefore").value(10000))
                .andExpect(jsonPath("$.balanceAfter").value(7000));
        // Confirms the independent balance route reports the persisted result.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(7000));
        // Confirms there are exactly two successful events with the newest withdrawal first.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
    }

    /** Rejects an overdraft without recording a ledger event or changing the balance. */
    @Test
    void insufficientFundsReturnsUnprocessableAndLeavesStateUnchanged() throws Exception {
        // Creates a wallet with no funds.
        JsonNode created = register("01 12 34 56 78");
        // Attempts an initial withdrawal and expects the business status HTTP 422.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1000")))
                .andExpect(status().isUnprocessableEntity());
        // Confirms the failed withdrawal left the zero balance and empty history intact.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(jsonPath("$.balance").value(0));
        // Confirms no successful transaction was created for the rejected operation.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    /** Allows a full-balance withdrawal to zero but rejects the next withdrawal. */
    @Test
    void fullWithdrawalToZeroThenAnotherWithdrawalIsRejected() throws Exception {
        // Creates a wallet for the exact-zero withdrawal scenario.
        JsonNode created = register("07 22 34 56 78");
        // Adds the starting balance.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated());
        // Withdraws the full balance and confirms zero is allowed.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("10000")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(0));
        // Attempts to withdraw after the balance reached zero and expects rejection.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/withdraw")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1")))
                .andExpect(status().isUnprocessableEntity());
        // Confirms the failed follow-up leaves the zero balance intact.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/balance"))
                .andExpect(jsonPath("$.balance").value(0));
        // Confirms only the deposit and full withdrawal appear in the ledger.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    /** Rejects zero and fractional XOF values before a mutation can begin. */
    @Test
    void rejectsInvalidMoneyAmounts() throws Exception {
        // Creates a wallet for request validation checks.
        JsonNode created = register("01 22 34 56 78");
        // Rejects a zero amount at the HTTP validation boundary.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("0")))
                .andExpect(status().isBadRequest());
        // Rejects a fractional XOF amount because XOF is stored in whole units.
        mockMvc.perform(post("/api/v1/wallets/" + created.get("walletId").asText() + "/deposit")
                        .contentType(APPLICATION_JSON)
                        .content(moneyJson("1.5")))
                .andExpect(status().isBadRequest());
        // Confirms invalid amounts create no ledger rows.
        mockMvc.perform(get("/api/v1/wallets/" + created.get("walletId").asText() + "/transactions"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    /** Registers a valid profile and parses the creation DTO. */
    private JsonNode register(String phoneNumber) throws Exception {
        // Sends a profile request and requires the route's HTTP 201 contract.
        MvcResult result = mockMvc.perform(post("/api/v1/users")
                        .contentType(APPLICATION_JSON)
                        .content(userJson(phoneNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        // Reads both generated identifiers from the JSON DTO.
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    /** Serializes valid profile fields with the supplied test number. */
    private String userJson(String phoneNumber) throws Exception {
        // Uses the same field names and JSON shapes as the Angular client.
        return objectMapper.writeValueAsString(Map.of(
                "firstName", "Awa",
                "lastName", "Kone",
                "phoneNumber", phoneNumber,
                "email", "awa@example.ci"
        ));
    }

    /** Builds the money request body used by deposit and withdrawal examples. */
    private String moneyJson(String amount) {
        // Keeps numeric JSON values unquoted so Jackson binds directly to BigDecimal.
        return "{\"amount\":" + amount + ",\"description\":\"integration test\"}";
    }
}
