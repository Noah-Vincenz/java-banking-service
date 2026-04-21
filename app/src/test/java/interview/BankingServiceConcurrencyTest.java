package interview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class BankingServiceConcurrencyTest {

    private BankingService service;

    @BeforeEach
    void setUp() {
        service = new BankingService();
    }

    @Test
    public void test_concurrentDepositsProduceCorrectBalance() throws InterruptedException {
        service.openAccount("A", 0);
        int threadCount = 100;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    service.deposit("A", 10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Executor timed out — possible deadlock");

        assertEquals(1000, service.getBalance("A"));
    }

    @Test
    public void test_concurrentWithdrawalsRespectBalance() throws InterruptedException {
        service.openAccount("A", 100);
        int threadCount = 200;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger failures = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    service.withdraw("A", 1);
                    successes.incrementAndGet();
                } catch (InsufficientFundsException e) {
                    failures.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Executor timed out — possible deadlock");

        assertEquals(100, successes.get());
        assertEquals(100, failures.get());
        assertEquals(0, service.getBalance("A"));
    }

    @Test
    public void test_concurrentTransfersConserveMoney() throws InterruptedException {
        service.openAccount("A", 1000);
        service.openAccount("B", 1000);
        int threadCount = 100;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    latch.await();
                    if (index < 50) {
                        service.transfer("A", "B", 10);
                    } else {
                        service.transfer("B", "A", 10);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Executor timed out — possible deadlock");

        int totalBalance = service.getBalance("A") + service.getBalance("B");
        assertEquals(2000, totalBalance);
    }

    @Test
    public void test_concurrentOpenAccountAllowsExactlyOne() throws InterruptedException {
        int threadCount = 100;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger duplicates = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    service.openAccount("A", 50);
                    successes.incrementAndGet();
                } catch (DuplicateAccountException e) {
                    duplicates.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Executor timed out — possible deadlock");

        assertEquals(1, successes.get());
        assertEquals(99, duplicates.get());
    }

    @Test
    public void test_concurrentDepositsProduceCorrectHistory() throws InterruptedException {
        service.openAccount("A", 0);
        int threadCount = 100;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    latch.await();
                    service.deposit("A", 10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown();
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Executor timed out — possible deadlock");

        List<Transaction> history = service.getTransactionHistory("A");
        assertEquals(100, history.size());
        for (Transaction t : history) {
            assertEquals(TransactionType.DEPOSIT, t.type());
            assertEquals(10, t.amount());
        }
    }
}
