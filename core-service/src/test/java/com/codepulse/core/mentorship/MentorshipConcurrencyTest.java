package com.codepulse.core.mentorship;

import com.codepulse.core.TestRsaJwtConfig;
import com.codepulse.core.integration.auth.AuthServiceClient;
import com.codepulse.core.integration.auth.AuthUserIdentity;
import com.codepulse.core.mentorship.dto.MentorshipRecordDto;
import com.codepulse.core.mentorship.entity.MentorshipStatus;
import com.codepulse.core.mentorship.repository.MentorStudentRepository;
import com.codepulse.core.mentorship.service.MentorshipService;
import com.codepulse.core.student.StudentProfile;
import com.codepulse.core.student.StudentProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestRsaJwtConfig.class, MentorshipConcurrencyTest.StubAuthConfig.class})
class MentorshipConcurrencyTest {

    private static final AuthUserIdentity MENTOR = new AuthUserIdentity(
            "conc-mentor-1", "Concurrent Mentor", "cmentor@example.com", "MENTOR", true, "ACTIVE"
    );

    @TestConfiguration
    static class StubAuthConfig {
        @Bean
        @Primary
        public AuthServiceClient stubAuthServiceClient() {
            return new AuthServiceClient(RestClient.create(), null) {
                @Override
                public Optional<AuthUserIdentity> getUserById(String userId) {
                    return MENTOR.userId().equals(userId) ? Optional.of(MENTOR) : Optional.empty();
                }

                @Override
                public Optional<AuthUserIdentity> lookupMentorByEmail(String email) {
                    return MENTOR.email().equalsIgnoreCase(email) ? Optional.of(MENTOR) : Optional.empty();
                }
            };
        }
    }

    @Autowired
    private MentorshipService mentorshipService;

    @Autowired
    private MentorStudentRepository mentorshipRepo;

    @Autowired
    private StudentProfileRepository studentRepo;

    private StudentProfile student;

    @BeforeEach
    void setUp() {
        mentorshipRepo.deleteAll();
        studentRepo.deleteAll();
        student = studentRepo.saveAndFlush(new StudentProfile(
                "conc-student-1",
                "Race Student",
                "race@example.com",
                "race_lc",
                true,
                false,
                false,
                true,
                Instant.now()
        ));
    }

    @Test
    void concurrentRequestCreationCreatesOnlyOnePendingRequest() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger fail = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> futures = List.of(
                    pool.submit(() -> run(ready, start, ok, fail,
                            () -> mentorshipService.createRequest(student.getUserId(), MENTOR.email()))),
                    pool.submit(() -> run(ready, start, ok, fail,
                            () -> mentorshipService.createRequest(student.getUserId(), MENTOR.email())))
            );
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(1, ok.get());
        assertEquals(1, fail.get());
        assertEquals(1, mentorshipRepo.findAll().size());
    }

    @Test
    void concurrentAcceptAttemptsAllowOnlyOneAcceptance() throws Exception {
        MentorshipRecordDto created = mentorshipService.createRequest(student.getUserId(), MENTOR.email());
        UUID requestId = created.id();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger fail = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> futures = List.of(
                    pool.submit(() -> run(ready, start, ok, fail,
                            () -> mentorshipService.acceptRequest(MENTOR.userId(), requestId))),
                    pool.submit(() -> run(ready, start, ok, fail,
                            () -> mentorshipService.acceptRequest(MENTOR.userId(), requestId)))
            );
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(1, ok.get());
        assertEquals(1, fail.get());
        assertEquals(MentorshipStatus.ACCEPTED, mentorshipRepo.findById(requestId).orElseThrow().getStatus());
    }

    private void run(CountDownLatch ready, CountDownLatch start, AtomicInteger ok, AtomicInteger fail, Runnable task) {
        ready.countDown();
        try {
            start.await();
            task.run();
            ok.incrementAndGet();
        } catch (Exception ex) {
            fail.incrementAndGet();
        }
    }
}
