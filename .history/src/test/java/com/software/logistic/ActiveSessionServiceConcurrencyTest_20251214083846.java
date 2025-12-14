package com.software.logistic;

import com.software.logistic.service.ActiveSessionService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

public class ActiveSessionServiceConcurrencyTest {

    @Test
    void lastWriteWinsUnderHighConcurrency() throws Exception {
        ActiveSessionService service = new ActiveSessionService();
        Long userId = 99L;

        int totalWrites = 1000;
        int poolSize = 100;
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(totalWrites);

        List<String> tokens = new ArrayList<>(totalWrites);
        for (int i = 0; i < totalWrites; i++) {
            String token = UUID.randomUUID().toString();
            tokens.add(token);
            executor.submit(() -> {
                try {
                    start.await();
                    service.setActiveToken(userId, token);
                } catch (InterruptedException ignored) {
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        done.await(20, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(20, TimeUnit.SECONDS);

        String lastToken = tokens.get(tokens.size() - 1);
        Assertions.assertTrue(service.isTokenActive(userId, lastToken), "最后一次写入的token应为有效");

        String firstToken = tokens.get(0);
        Assertions.assertFalse(service.isTokenActive(userId, firstToken), "早期token应被失效");
    }
}
