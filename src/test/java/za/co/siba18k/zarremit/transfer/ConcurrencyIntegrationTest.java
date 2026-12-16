package za.co.siba18k.zarremit.transfer;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import za.co.siba18k.zarremit.wallet.InsufficientFundsException;
import za.co.siba18k.zarremit.wallet.Wallet;
import za.co.siba18k.zarremit.wallet.WalletRepository;
import za.co.siba18k.zarremit.wallet.WalletService;
import za.co.siba18k.zarremit.webhook.PaymentWebhookRepository;

/**
 * Multi-threaded concurrency proofs for Module 2:
 *  1. Pessimistic row locks prevent double-spend under 20 simultaneous withdrawals.
 *  2. Consistent UUID lock ordering prevents deadlocks under simultaneous A->B and B->A transfers.
 */
@SpringBootTest
class ConcurrencyIntegrationTest {

    @Autowired
    private WalletService walletService;

    @Autowired
    private TransferService transferService;

    @Autowired
    private PaymentWebhookRepository paymentWebhookRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private WalletRepository walletRepository;

    @BeforeEach
    void setUp() {
        paymentWebhookRepository.deleteAll();
        transferRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Test
    @DisplayName("20 concurrent R100 withdrawals on a R500 wallet allow exactly 5 and leave R0.00")
    void concurrentWithdrawalsCannotOverdraft() throws Exception {
        Wallet wallet = walletService.createWallet("Sibahle", "0658648283");
        walletService.deposit(wallet.getId(), new BigDecimal("500.00"));

        int threads = 20;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        walletService.withdraw(wallet.getId(), new BigDecimal("100.00"));
                        succeeded.incrementAndGet();
                    } catch (InsufficientFundsException ex) {
                        rejected.incrementAndGet();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        }

        assertThat(succeeded.get()).isEqualTo(5);
        assertThat(rejected.get()).isEqualTo(15);
        assertThat(walletService.getWallet(wallet.getId()).getBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Simultaneous opposite transfers (A->B and B->A) never deadlock and conserve total ZAR")
    void oppositeTransfersDoNotDeadlock() throws Exception {
        Wallet a = walletService.createWallet("Alice", "0821111111");
        Wallet b = walletService.createWallet("Bob", "0822222222");
        walletService.deposit(a.getId(), new BigDecimal("1000.00"));
        walletService.deposit(b.getId(), new BigDecimal("1000.00"));

        int pairs = 10;
        int totalTasks = pairs * 2;
        CountDownLatch ready = new CountDownLatch(totalTasks);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(totalTasks)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < pairs; i++) {
                int idx = i;
                futures.add(pool.submit(() -> runTransfer(ready, start, "a-to-b-" + idx, a.getId(), b.getId())));
                futures.add(pool.submit(() -> runTransfer(ready, start, "b-to-a-" + idx, b.getId(), a.getId())));
            }
            assertThat(ready.await(15, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<?> f : futures) {
                f.get(30, TimeUnit.SECONDS); // would fail if any deadlock or unhandled exception occurred
            }
        }

        BigDecimal balA = walletService.getWallet(a.getId()).getBalance();
        BigDecimal balB = walletService.getWallet(b.getId()).getBalance();
        assertThat(balA).isEqualByComparingTo("1000.00");
        assertThat(balB).isEqualByComparingTo("1000.00");
        assertThat(transferRepository.count()).isEqualTo(pairs * 2L);
    }

    private void runTransfer(CountDownLatch ready, CountDownLatch start, String key, UUID from, UUID to) {
        ready.countDown();
        try {
            start.await();
            transferService.transferBetweenWallets(key, from, to, new BigDecimal("10.00"));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
