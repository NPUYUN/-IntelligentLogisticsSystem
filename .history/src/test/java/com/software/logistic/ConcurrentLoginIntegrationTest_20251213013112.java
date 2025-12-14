package com.software.logistic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.software.logistic.entity.User;
import com.software.logistic.repository.UserRepository;
import com.software.logistic.utils.PasswordUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ConcurrentLoginIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    void setupUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword(PasswordUtil.encryptPassword("password123"));
        user.setRole("customer");
        user.setStatus(1);
        userRepository.save(user);
    }

    @Test
    void testConcurrentLoginAndSingleDeviceEnforcement() throws Exception {
        int totalRequests = 1000;
        int batchSize = 200;
        int threadPoolSize = batchSize;
        ExecutorService executor = Executors.newFixedThreadPool(threadPoolSize);
        AtomicReference<String> firstToken = new AtomicReference<>();
        AtomicReference<String> lastToken = new AtomicReference<>();
        int okCount = 0;

        for (int batch = 0; batch < totalRequests / batchSize; batch++) {
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(batchSize);
            List<Future<Integer>> futures = new ArrayList<>(batchSize);

            for (int i = 0; i < batchSize; i++) {
                futures.add(executor.submit(() -> {
                    startLatch.await();
                    try {
                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(MediaType.APPLICATION_JSON);
                        String body = "{\"account\":\"testuser\",\"password\":\"password123\",\"role\":\"customer\"}";
                        ResponseEntity<String> resp = restTemplate.postForEntity("/api/login", new HttpEntity<>(body, headers), String.class);
                        if (resp.getStatusCode() == HttpStatus.OK && resp.getBody() != null) {
                            JsonNode root = objectMapper.readTree(resp.getBody());
                            JsonNode data = root.get("data");
                            if (data != null && data.has("token")) {
                                String token = data.get("token").asText();
                                if (firstToken.get() == null) {
                                    firstToken.compareAndSet(null, token);
                                }
                                lastToken.set(token);
                            }
                        }
                        return resp.getStatusCode().value();
                    } finally {
                        doneLatch.countDown();
                    }
                }));
            }

            startLatch.countDown();
            doneLatch.await(30, TimeUnit.SECONDS);

            for (Future<Integer> f : futures) {
                Integer s = f.get(10, TimeUnit.SECONDS);
                if (s == HttpStatus.OK.value()) okCount++;
            }
        }

        executor.shutdown();
        executor.awaitTermination(60, TimeUnit.SECONDS);

        Assertions.assertEquals(totalRequests, okCount, "所有并发登录请求应返回200");
        Assertions.assertNotNull(firstToken.get(), "应拿到第一个登录token");
        Assertions.assertNotNull(lastToken.get(), "应拿到最后一个登录token");

        HttpHeaders oldHeaders = new HttpHeaders();
        oldHeaders.set("Authorization", "Bearer " + firstToken.get());
        ResponseEntity<String> oldTokenResp = restTemplate.exchange("/pcas.json", HttpMethod.GET, new HttpEntity<>(null, oldHeaders), String.class);
        Assertions.assertEquals(HttpStatus.UNAUTHORIZED, oldTokenResp.getStatusCode(), "旧token应被判定为无效");

        HttpHeaders newHeaders = new HttpHeaders();
        newHeaders.set("Authorization", "Bearer " + lastToken.get());
        ResponseEntity<String> newTokenResp = restTemplate.exchange("/pcas.json", HttpMethod.GET, new HttpEntity<>(null, newHeaders), String.class);
        Assertions.assertEquals(HttpStatus.OK, newTokenResp.getStatusCode(), "最新token应为有效");
    }
}
