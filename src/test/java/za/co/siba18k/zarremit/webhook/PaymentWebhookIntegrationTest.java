package za.co.siba18k.zarremit.webhook;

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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import za.co.siba18k.zarremit.transfer.TransferRepository;
import za.co.siba18k.zarremit.wallet.WalletRepository;

/** Integration tests for signed HMAC-SHA256 payment webhooks and OpenAPI documentation. */
@SpringBootTest
class PaymentWebhookIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private HmacSignatureVerifier signatureVerifier;

    @Autowired
    private PaymentWebhookRepository webhookRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private WalletRepository walletRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        webhookRepository.deleteAll();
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

    @Test
    void signedDepositSettledCreditsWalletOnceAndDeduplicatesRetry() throws Exception {
        String walletId = createWallet("Sibahle", "0658648283");
        String payload = """
                {
                  "eventId": "pf_evt_1001",
                  "provider": "PAYFAST_SIM",
                  "eventType": "DEPOSIT_SETTLED",
                  "walletId": "%s",
                  "amount": 1500.00
                }
                """.formatted(walletId);
        String sig = "sha256=" + signatureVerifier.sign(payload);

        // First delivery credits R1,500.00
        mvc.perform(post("/api/v1/webhooks/payments")
                        .header("X-Webhook-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string("Webhook-Duplicate", "false"))
                .andExpect(jsonPath("$.status").value("PROCESSED"))
                .andExpect(jsonPath("$.duplicate").value(false));

        // Gateway retry with same eventId -> 200 OK, zero double-credit
        mvc.perform(post("/api/v1/webhooks/payments")
                        .header("X-Webhook-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string("Webhook-Duplicate", "true"))
                .andExpect(jsonPath("$.duplicate").value(true));

        mvc.perform(get("/api/v1/wallets/{id}", walletId))
                .andExpect(jsonPath("$.balance").value(1500.00));

        mvc.perform(get("/api/v1/wallets/{id}/webhooks", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventId").value("pf_evt_1001"));
    }

    @Test
    void depositFailedEventRecordsAuditWithoutCreditingWallet() throws Exception {
        String walletId = createWallet("Sibahle", "0658648283");
        String payload = """
                {
                  "eventId": "pf_evt_failed_01",
                  "provider": "PAYFAST_SIM",
                  "eventType": "DEPOSIT_FAILED",
                  "walletId": "%s",
                  "amount": 500.00
                }
                """.formatted(walletId);
        String sig = signatureVerifier.sign(payload);

        mvc.perform(post("/api/v1/webhooks/payments")
                        .header("X-Webhook-Signature", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IGNORED_FAILED_EVENT"));

        mvc.perform(get("/api/v1/wallets/{id}", walletId))
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void tamperedOrUnsignedWebhookReturns401AndLeavesBalanceUntouched() throws Exception {
        String walletId = createWallet("Sibahle", "0658648283");
        String signedBody = """
                {"eventId":"pf_evt_tamper","provider":"PAYFAST_SIM","eventType":"DEPOSIT_SETTLED","walletId":"%s","amount":100.00}
                """.formatted(walletId);
        String tamperedBody = signedBody.replace("100.00", "9999.00");
        String sigForOriginal = signatureVerifier.sign(signedBody);

        // Tampered amount rejected with 401
        mvc.perform(post("/api/v1/webhooks/payments")
                        .header("X-Webhook-Signature", sigForOriginal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tamperedBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Invalid webhook signature"));

        // Missing header rejected with 401
        mvc.perform(post("/api/v1/webhooks/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signedBody))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/wallets/{id}", walletId))
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void openApiDocsEndpointExposesSpec() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ZAR-Remit API"))
                .andExpect(jsonPath("$.paths['/api/v1/wallets']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/webhooks/payments']").exists());
    }
}
