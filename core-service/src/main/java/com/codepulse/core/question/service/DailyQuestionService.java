package com.codepulse.core.question.service;

import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.integration.geeksforgeeks.service.GeeksForGeeksService;
import com.codepulse.core.integration.leetcode.service.LeetCodeService;
import com.codepulse.core.question.dto.DailyQuestionDto;
import com.codepulse.core.question.dto.DailyQuestionsResponseDto;
import com.codepulse.core.question.entity.DailyQuestion;
import com.codepulse.core.question.repository.DailyQuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

@Service
public class DailyQuestionService {

    private static final Logger log = LoggerFactory.getLogger(DailyQuestionService.class);
    private static final ZoneId UTC = ZoneId.of("UTC");
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final DailyQuestionRepository repository;
    private final LeetCodeService leetCodeService;
    private final GeeksForGeeksService gfgService;
    private final Clock clock;

    public DailyQuestionService(
            DailyQuestionRepository repository,
            LeetCodeService leetCodeService,
            GeeksForGeeksService gfgService,
            Clock clock
    ) {
        this.repository = repository;
        this.leetCodeService = leetCodeService;
        this.gfgService = gfgService;
        this.clock = clock;
    }

    public DailyQuestionsResponseDto getAllDailyQuestions() {
        return new DailyQuestionsResponseDto(
                getDailyQuestion(QuestionPlatform.LEETCODE),
                getDailyQuestion(QuestionPlatform.GEEKSFORGEEKS)
        );
    }

    public DailyQuestionDto getDailyQuestion(QuestionPlatform platform) {
        ZoneId zone = platform == QuestionPlatform.GEEKSFORGEEKS ? IST : UTC;
        LocalDate today = LocalDate.now(clock.withZone(zone));

        Optional<DailyQuestion> todayStored = repository.findByPlatformAndQuestionDate(platform, today);
        if (todayStored.isPresent()) {
            return DailyQuestionDto.from(todayStored.get(), false);
        }

        try {
            NormalizedDailyQuestion fetched = platform == QuestionPlatform.LEETCODE
                    ? leetCodeService.fetchDailyChallenge()
                    : gfgService.fetchDailyQuestion();
            DailyQuestion saved = persistIdempotently(fetched);
            boolean stale = !saved.getQuestionDate().equals(today);
            return DailyQuestionDto.from(saved, stale);
        } catch (ExternalApiException ex) {
            log.warn("Could not fetch {} daily question: {}", platform, ex.getCode());
            Optional<DailyQuestion> latestFallback = repository.findFirstByPlatformOrderByQuestionDateDesc(platform);
            if (latestFallback.isPresent()) {
                // Explicitly mark fallback as stale so yesterday's question is never mislabeled as today's
                DailyQuestion fallback = latestFallback.get();
                boolean stale = !fallback.getQuestionDate().equals(today);
                return DailyQuestionDto.from(fallback, stale);
            }
            return DailyQuestionDto.unavailable(platform, ex.getMessage());
        }
    }

    @Transactional
    public DailyQuestion persistIdempotently(NormalizedDailyQuestion normalized) {
        Instant now = Instant.now(clock);
        Optional<DailyQuestion> existing = repository.findByPlatformAndQuestionDate(
                normalized.platform(),
                normalized.questionDate()
        );
        if (existing.isPresent()) {
            DailyQuestion entity = existing.get();
            entity.mergeNonEmpty(
                    normalized.externalProblemId(),
                    normalized.title(),
                    normalized.slug(),
                    normalized.difficulty(),
                    normalized.originalDifficulty(),
                    normalized.problemHtml(),
                    normalized.examples(),
                    normalized.constraints(),
                    normalized.expectedTimeComplexity(),
                    normalized.expectedAuxiliarySpaceComplexity(),
                    normalized.contentAvailability(),
                    normalized.problemUrl(),
                    now
            );
            return repository.saveAndFlush(entity);
        }

        DailyQuestion created = new DailyQuestion(
                normalized.platform(),
                normalized.externalProblemId(),
                normalized.title(),
                normalized.slug(),
                normalized.difficulty(),
                normalized.originalDifficulty(),
                normalized.problemHtml(),
                normalized.examples(),
                normalized.constraints(),
                normalized.expectedTimeComplexity(),
                normalized.expectedAuxiliarySpaceComplexity(),
                normalized.contentAvailability(),
                normalized.problemUrl(),
                normalized.questionDate(),
                normalized.sourceTimezone(),
                now
        );
        try {
            return repository.saveAndFlush(created);
        } catch (DataIntegrityViolationException ex) {
            return repository.findByPlatformAndQuestionDate(normalized.platform(), normalized.questionDate())
                    .orElseThrow(() -> ex);
        }
    }
}
