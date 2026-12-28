package com.codepulse.core.question.entity;

import com.codepulse.core.integration.common.ContentAvailability;
import com.codepulse.core.integration.common.QuestionDifficulty;
import com.codepulse.core.integration.common.QuestionPlatform;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "daily_questions",
        uniqueConstraints = @UniqueConstraint(name = "ux_daily_questions_platform_date", columnNames = {"platform", "question_date"})
)
public class DailyQuestion {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "platform", length = 20, nullable = false)
    private QuestionPlatform platform;

    @Column(name = "external_id", length = 100)
    private String externalProblemId;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "slug", length = 255)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", length = 30, nullable = false)
    private QuestionDifficulty difficulty;

    @Column(name = "original_difficulty", length = 50)
    private String originalDifficulty;

    @Column(name = "problem_html", columnDefinition = "TEXT")
    private String problemHtml;

    @Column(name = "examples", columnDefinition = "TEXT")
    private String examples;

    @Column(name = "constraints", columnDefinition = "TEXT")
    private String constraints;

    @Column(name = "expected_time_complexity", length = 100)
    private String expectedTimeComplexity;

    @Column(name = "expected_auxiliary_space_complexity", length = 100)
    private String expectedAuxiliarySpaceComplexity;

    @Column(name = "content_mode", length = 30, nullable = false)
    private String contentMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_availability", length = 30, nullable = false)
    private ContentAvailability contentAvailability;

    @Column(name = "problem_url", length = 500, nullable = false)
    private String problemUrl;

    @Column(name = "question_date", nullable = false)
    private LocalDate questionDate;

    @Column(name = "source_timezone", length = 40, nullable = false)
    private String sourceTimezone;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DailyQuestion() {
    }

    public DailyQuestion(
            QuestionPlatform platform,
            String externalProblemId,
            String title,
            String slug,
            QuestionDifficulty difficulty,
            String originalDifficulty,
            String problemHtml,
            String examples,
            String constraints,
            String expectedTimeComplexity,
            String expectedAuxiliarySpaceComplexity,
            ContentAvailability contentAvailability,
            String problemUrl,
            LocalDate questionDate,
            String sourceTimezone,
            Instant now
    ) {
        this.id = UUID.randomUUID();
        this.platform = platform;
        this.externalProblemId = externalProblemId;
        this.title = title;
        this.slug = slug;
        this.difficulty = difficulty == null ? QuestionDifficulty.UNKNOWN : difficulty;
        this.originalDifficulty = originalDifficulty;
        this.problemHtml = problemHtml;
        this.examples = examples;
        this.constraints = constraints;
        this.expectedTimeComplexity = expectedTimeComplexity;
        this.expectedAuxiliarySpaceComplexity = expectedAuxiliarySpaceComplexity;
        this.contentMode = contentAvailability == null ? ContentAvailability.METADATA_ONLY.name() : contentAvailability.name();
        this.contentAvailability = contentAvailability == null ? ContentAvailability.METADATA_ONLY : contentAvailability;
        this.problemUrl = problemUrl;
        this.questionDate = questionDate;
        this.sourceTimezone = sourceTimezone == null ? "UTC" : sourceTimezone;
        this.fetchedAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public QuestionPlatform getPlatform() { return platform; }
    public String getExternalProblemId() { return externalProblemId; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public QuestionDifficulty getDifficulty() { return difficulty; }
    public String getOriginalDifficulty() { return originalDifficulty; }
    public String getProblemHtml() { return problemHtml; }
    public String getExamples() { return examples; }
    public String getConstraints() { return constraints; }
    public String getExpectedTimeComplexity() { return expectedTimeComplexity; }
    public String getExpectedAuxiliarySpaceComplexity() { return expectedAuxiliarySpaceComplexity; }
    public ContentAvailability getContentAvailability() { return contentAvailability; }
    public String getProblemUrl() { return problemUrl; }
    public LocalDate getQuestionDate() { return questionDate; }
    public String getSourceTimezone() { return sourceTimezone; }
    public Instant getFetchedAt() { return fetchedAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    /**
     * Merges non-empty metadata without overwriting valid existing stored content with null/incomplete values.
     */
    public void mergeNonEmpty(
            String externalProblemId,
            String title,
            String slug,
            QuestionDifficulty difficulty,
            String originalDifficulty,
            String problemHtml,
            String examples,
            String constraints,
            String expectedTimeComplexity,
            String expectedAuxiliarySpaceComplexity,
            ContentAvailability contentAvailability,
            String problemUrl,
            Instant now
    ) {
        if (externalProblemId != null) this.externalProblemId = externalProblemId;
        if (title != null && !title.isBlank()) this.title = title;
        if (slug != null) this.slug = slug;
        if (difficulty != null && difficulty != QuestionDifficulty.UNKNOWN) this.difficulty = difficulty;
        if (originalDifficulty != null) this.originalDifficulty = originalDifficulty;
        if (problemHtml != null) this.problemHtml = problemHtml;
        if (examples != null) this.examples = examples;
        if (constraints != null) this.constraints = constraints;
        if (expectedTimeComplexity != null) this.expectedTimeComplexity = expectedTimeComplexity;
        if (expectedAuxiliarySpaceComplexity != null) this.expectedAuxiliarySpaceComplexity = expectedAuxiliarySpaceComplexity;
        if (contentAvailability != null && contentAvailability != ContentAvailability.UNAVAILABLE) {
            this.contentAvailability = contentAvailability;
            this.contentMode = contentAvailability.name();
        }
        if (problemUrl != null && !problemUrl.isBlank()) this.problemUrl = problemUrl;
        this.updatedAt = now;
    }
}
