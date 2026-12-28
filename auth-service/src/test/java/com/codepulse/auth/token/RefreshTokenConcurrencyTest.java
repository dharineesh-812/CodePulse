package com.codepulse.auth.token;

import com.codepulse.auth.exception.InvalidTokenException;
import com.codepulse.auth.user.entity.AccountStatus;
import com.codepulse.auth.user.entity.User;
import com.codepulse.auth.user.entity.UserRole;
import com.codepulse.auth.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.codepulse.auth.TestMailConfig;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestMailConfig.class)
class RefreshTokenConcurrencyTest {

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestMailConfig.RecordingMailSender mailSender;

    @BeforeEach
    void cleanDb() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void concurrentRefreshAllowsExactlyOneRotation() throws Exception {
        User user = userRepository.save(new User(
                "Race User",
                "race@example.com",
                "$2a$10$dummyhashvalue123456789012345678901234567890123456",
                UserRole.STUDENT,
                true,
                AccountStatus.ACTIVE,
                Instant.now()
        ));
        RefreshTokenService.IssuedRefreshToken issued = refreshTokenService.issue(user);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> futures = List.of(
                    pool.submit(() -> attemptRotate(issued.rawToken(), ready, start, successes, failures)),
                    pool.submit(() -> attemptRotate(issued.rawToken(), ready, start, successes, failures))
            );
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(1, successes.get(), "Exactly one concurrent refresh request must succeed");
        assertEquals(1, failures.get(), "Exactly one concurrent refresh request must be rejected");
        long activeCount = refreshTokenRepository.findAll().stream()
                .filter(rt -> !rt.isRevoked())
                .count();
        assertEquals(1, activeCount, "Only one replacement refresh token may remain active");
    }

    private void attemptRotate(
            String rawToken,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger successes,
            AtomicInteger failures
    ) {
        ready.countDown();
        try {
            start.await();
            refreshTokenService.rotate(rawToken);
            successes.incrementAndGet();
        } catch (InvalidTokenException ex) {
            failures.incrementAndGet();
        } catch (Exception ex) {
            // Concurrent lock/transaction contention should also not produce a second valid token
            failures.incrementAndGet();
        }
    }
}
