package za.co.siba18k.zarremit.wallet;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import za.co.siba18k.zarremit.transfer.TransferRepository;
import za.co.siba18k.zarremit.webhook.PaymentWebhookRepository;

/**
 * Full-stack integration tests backed by Flyway SQL migrations + Spring Data JPA.
 */
@SpringBootTest
class WalletControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private PaymentWebhookRepository paymentWebhookRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private WalletRepository walletRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        paymentWebhookRepository.deleteAll();
        transferRepository.deleteAll();
        walletRepository.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private String createWallet(String name, String phone) throws Exception {
        String body = mvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName": "%s", "phoneNumber": "%s"}
                                """.formatted(name, phone)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions postAmount(String id, String action, String amount) throws Exception {
        return mvc.perform(post("/api/v1/wallets/{id}/{action}", id, action)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\": " + amount + "}"));
    }

    @Test
    void createWalletReturns201WithLocationHeader() throws Exception {
        mvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\": \"Sibahle Dube\", \"phoneNumber\": \"0658648283\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/wallets/")))
                .andExpect(jsonPath("$.ownerName").value("Sibahle Dube"))
                .andExpect(jsonPath("$.phoneNumber").value("+27658648283"))
                .andExpect(jsonPath("$.currency").value("ZAR"))
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void invalidCreateRequestReturnsAllFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\": \"\", \"phoneNumber\": \"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.ownerName").exists())
                .andExpect(jsonPath("$.errors.phoneNumber").exists());
    }

    @Test
    void duplicatePhoneReturns409() throws Exception {
        createWallet("First", "0821234567");
        mvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\": \"Second\", \"phoneNumber\": \"+27821234567\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate wallet"));
    }

    @Test
    void depositThenWithdrawUpdatesBalance() throws Exception {
        String id = createWallet("Lebo", "0731112222");
        postAmount(id, "deposits", "1000.00").andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000.00));
        postAmount(id, "withdrawals", "250.50").andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(749.50));
        mvc.perform(get("/api/v1/wallets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(749.50));
    }

    @Test
    void overdraftReturns422() throws Exception {
        String id = createWallet("Lebo", "0731112222");
        postAmount(id, "deposits", "100.00");
        postAmount(id, "withdrawals", "100.01")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Insufficient funds"));
    }

    @Test
    void invalidAmountsReturn400() throws Exception {
        String id = createWallet("Lebo", "0731112222");
        postAmount(id, "deposits", "0").andExpect(status().isBadRequest());
        postAmount(id, "deposits", "-5").andExpect(status().isBadRequest());
        postAmount(id, "deposits", "10.999").andExpect(status().isBadRequest());
        postAmount(id, "deposits", "50000.01").andExpect(status().isBadRequest());
    }

    @Test
    void unknownWalletReturns404() throws Exception {
        mvc.perform(get("/api/v1/wallets/{id}", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Wallet not found"));
    }

    @Test
    void malformedIdReturns400() throws Exception {
        mvc.perform(get("/api/v1/wallets/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listReturnsAllWallets() throws Exception {
        createWallet("A One", "0611111111");
        createWallet("B Two", "0622222222");
        mvc.perform(get("/api/v1/wallets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
