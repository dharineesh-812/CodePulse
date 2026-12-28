package com.codepulse.core.question.repository;

import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.entity.DailyQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface DailyQuestionRepository extends JpaRepository<DailyQuestion, UUID> {
    Optional<DailyQuestion> findByPlatformAndQuestionDate(QuestionPlatform platform, LocalDate questionDate);
    Optional<DailyQuestion> findFirstByPlatformOrderByQuestionDateDesc(QuestionPlatform platform);
}
