package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.Reconciliation;
import dev.tifuseini.ledger.TestcontainersConfiguration;
import dev.tifuseini.ledger.accounts.boundary.AccountService;
import dev.tifuseini.ledger.accounts.entity.InsufficientFundsException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ConcurrencyTest {

    @Autowired
    AccountService accountService;

    @Autowired
    TransferService transferService;

    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void ledgerStillBalances() {
        Reconciliation.assertLedgerBalances(jdbc);
    }

    @Test
    void concurrentTransfersFromOneAccountLoseNothing() throws Exception {
        UUID from = openGhsWith("100.00");
        UUID to = openGhs();

        List<Throwable> failures = runAtOnce(20,
                () -> transferService.transfer(key(), from, to, new BigDecimal("1.00"), "GHS"));

        assertThat(failures).isEmpty();
        assertThat(balance(from)).isEqualByComparingTo("80.00");
        assertThat(balance(to)).isEqualByComparingTo("20.00");
    }

    @Test
    void concurrentTransfersCannotOverdraw() throws Exception {
        UUID from = openGhsWith("10.00");
        UUID to = openGhs();

        List<Throwable> failures = runAtOnce(2,
                () -> transferService.transfer(key(), from, to, new BigDecimal("10.00"), "GHS"));

        assertThat(failures).singleElement().isInstanceOf(InsufficientFundsException.class);
        assertThat(balance(from)).isEqualByComparingTo("0.00");
    }

    @Test
    void oppositeTransfersDoNotDeadlock() throws Exception {
        UUID a = openGhsWith("100.00");
        UUID b = openGhsWith("100.00");

        List<Throwable> failures = runAtOnce(20, i -> i % 2 == 0
                ? () -> transferService.transfer(key(), a, b, new BigDecimal("1.00"), "GHS")
                : () -> transferService.transfer(key(), b, a, new BigDecimal("1.00"), "GHS"));

        assertThat(failures).isEmpty();
        assertThat(balance(a)).isEqualByComparingTo("100.00");
        assertThat(balance(b)).isEqualByComparingTo("100.00");
    }

    @Test
    void sameKeyRacingMovesMoneyOnce() throws Exception {
        UUID from = openGhsWith("100.00");
        UUID to = openGhs();
        String key = key();

        List<Throwable> failures = runAtOnce(5,
                () -> transferService.transfer(key, from, to, new BigDecimal("10.00"), "GHS"));

        assertThat(failures).allMatch(IdempotencyKeyConflictException.class::isInstance);
        assertThat(balance(from)).isEqualByComparingTo("90.00");
    }

    private List<Throwable> runAtOnce(int threads, Callable<?> task) throws InterruptedException {
        return runAtOnce(threads, i -> task);
    }

    // every thread waits at the latch -> all transactions really start together
    private List<Throwable> runAtOnce(int threads, TaskFactory tasks) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                Callable<?> task = tasks.task(i);
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
        }
        List<Throwable> failures = new ArrayList<>();
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        return failures;
    }

    interface TaskFactory {
        Callable<?> task(int index);
    }

    private UUID openGhs() {
        return accountService.open("GHS").getId();
    }

    private UUID openGhsWith(String amount) {
        UUID account = openGhs();
        transferService.deposit(key(), account, new BigDecimal(amount), "GHS");
        return account;
    }

    private BigDecimal balance(UUID account) {
        return accountService.get(account).getBalance();
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }
}
