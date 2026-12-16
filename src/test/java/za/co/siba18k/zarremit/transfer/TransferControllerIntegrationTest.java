package za.co.siba18k.zarremit.transfer;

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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import za.co.siba18k.zarremit.wallet.WalletRepository;
import za.co.siba18k.zarremit.webhook.PaymentWebhookRepository;

/** End-to-end HTTP integration tests for transfers, remittances, idempotency, and FX quotes. */
@SpringBootTest
class TransferControllerIntegrationTest {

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

    private String createFundedWallet(String name, String phone, String initialZar) throws Exception {
        String created = mvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName": "%s", "phoneNumber": "%s"}
                                """.formatted(name, phone)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");
        if (initialZar != null) {
            mvc.perform(post("/api/v1/wallets/{id}/deposits", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": " + initialZar + "}"))
                    .andExpect(status().isOk());
        }
        return id;
    }

    @Test
    void walletTransferMovesFundsAndReplaysIdempotentlyWithoutDoubleCharge() throws Exception {
        String alice = createFundedWallet("Alice", "0821111111", "1000.00");
        String bob = createFundedWallet("Bob", "0822222222", "200.00");
        String payload = """
                {"sourceWalletId": "%s", "destinationWalletId": "%s", "amount": 350.00}
                """.formatted(alice, bob);

        String first = mvc.perform(post("/api/v1/transfers/wallet")
                        .header("Idempotency-Key", "tx-alice-bob-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/transfers/")))
                .andExpect(header().string("Idempotent-Replayed", "false"))
                .andExpect(jsonPath("$.transferType").value("WALLET_TRANSFER"))
                .andExpect(jsonPath("$.sourceAmount").value(350.00))
                .andExpect(jsonPath("$.feeAmount").value(0.00))
                .andReturn().getResponse().getContentAsString();
        String transferId = JsonPath.read(first, "$.id");

        // Retry with same Idempotency-Key -> returns exact same transfer, 200 OK, zero double-debit
        mvc.perform(post("/api/v1/transfers/wallet")
                        .header("Idempotency-Key", "tx-alice-bob-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(transferId));

        // Verify balances were only moved ONCE
        mvc.perform(get("/api/v1/wallets/{id}", alice)).andExpect(jsonPath("$.balance").value(650.00));
        mvc.perform(get("/api/v1/wallets/{id}", bob)).andExpect(jsonPath("$.balance").value(550.00));
    }

    @Test
    void reusingIdempotencyKeyWithDifferentAmountReturns409() throws Exception {
        String alice = createFundedWallet("Alice", "0821111111", "1000.00");
        String bob = createFundedWallet("Bob", "0822222222", null);

        mvc.perform(post("/api/v1/transfers/wallet")
                        .header("Idempotency-Key", "tx-conflict-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceWalletId": "%s", "destinationWalletId": "%s", "amount": 100.00}
                                """.formatted(alice, bob)))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/transfers/wallet")
                        .header("Idempotency-Key", "tx-conflict-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceWalletId": "%s", "destinationWalletId": "%s", "amount": 200.00}
                                """.formatted(alice, bob)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Idempotency conflict"));
    }

    @Test
    void missingIdempotencyHeaderReturns400() throws Exception {
        String alice = createFundedWallet("Alice", "0821111111", "500.00");
        String bob = createFundedWallet("Bob", "0822222222", null);

        mvc.perform(post("/api/v1/transfers/wallet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceWalletId": "%s", "destinationWalletId": "%s", "amount": 50.00}
                                """.formatted(alice, bob)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Missing required header"));
    }

    @Test
    void selfTransferReturns400() throws Exception {
        String alice = createFundedWallet("Alice", "0821111111", "500.00");

        mvc.perform(post("/api/v1/transfers/wallet")
                        .header("Idempotency-Key", "tx-self-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceWalletId": "%s", "destinationWalletId": "%s", "amount": 50.00}
                                """.formatted(alice, alice)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crossBorderRemittanceDebitsPrincipalPlusFeeAndRecordsFxDetails() throws Exception {
        String sibahle = createFundedWallet("Sibahle", "0658648283", "2000.00");

        mvc.perform(post("/api/v1/transfers/remittance")
                        .header("Idempotency-Key", "remit-zim-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": "%s",
                                  "targetCurrency": "USD",
                                  "amountZar": 1000.00,
                                  "recipientName": "Tendai Dube",
                                  "recipientPhone": "+263771234567"
                                }
                                """.formatted(sibahle)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transferType").value("REMITTANCE"))
                .andExpect(jsonPath("$.targetCurrency").value("USD"))
                .andExpect(jsonPath("$.sourceAmount").value(1000.00))
                .andExpect(jsonPath("$.feeAmount").value(25.00))
                .andExpect(jsonPath("$.totalDebitZar").value(1025.00))
                .andExpect(jsonPath("$.targetAmount").value(55.00))
                .andExpect(jsonPath("$.recipientName").value("Tendai Dube"));

        // R2000 - R1025 = R975 left
        mvc.perform(get("/api/v1/wallets/{id}", sibahle))
                .andExpect(jsonPath("$.balance").value(975.00));

        // Wallet transfer history includes the remittance
        mvc.perform(get("/api/v1/wallets/{id}/transfers", sibahle))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idempotencyKey").value("remit-zim-001"));
    }

    @Test
    void remittanceChecksPrincipalPlusFeeAgainstBalance() throws Exception {
        // R1000 balance is not enough for R1000 + R25 fee = R1025
        String sibahle = createFundedWallet("Sibahle", "0658648283", "1000.00");

        mvc.perform(post("/api/v1/transfers/remittance")
                        .header("Idempotency-Key", "remit-lowbal-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": "%s",
                                  "targetCurrency": "USD",
                                  "amountZar": 1000.00,
                                  "recipientName": "Tendai Dube",
                                  "recipientPhone": "+263771234567"
                                }
                                """.formatted(sibahle)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Insufficient funds"));

        // Balance must be untouched after rollback
        mvc.perform(get("/api/v1/wallets/{id}", sibahle))
                .andExpect(jsonPath("$.balance").value(1000.00));
    }

    @Test
    void fxQuoteEndpointReturnsQuoteAndRejectsUnsupportedCorridor() throws Exception {
        mvc.perform(get("/api/v1/fx/quotes?amountZar=1000.00&to=USD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetCurrency").value("USD"))
                .andExpect(jsonPath("$.feeZar").value(25.00))
                .andExpect(jsonPath("$.targetAmount").value(55.00));

        mvc.perform(get("/api/v1/fx/quotes?amountZar=1000.00&to=EUR"))
                .andExpect(status().isBadRequest());
    }
}
