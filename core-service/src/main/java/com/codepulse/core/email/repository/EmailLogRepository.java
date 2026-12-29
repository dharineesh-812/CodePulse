package com.codepulse.core.email.repository;

import com.codepulse.core.email.entity.EmailDeliveryStatus;
import com.codepulse.core.email.entity.EmailLog;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {

    Optional<EmailLog> findByStudent_IdAndQuestion_Id(UUID studentId, UUID questionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmailLog e WHERE e.student.id = :studentId AND e.question.id = :questionId")
    Optional<EmailLog> findForUpdateByStudentAndQuestion(
            @Param("studentId") UUID studentId,
            @Param("questionId") UUID questionId
    );

    @Query("""
            SELECT e FROM EmailLog e
            JOIN FETCH e.student
            JOIN FETCH e.question
            WHERE e.deliveryStatus = :status
              AND e.nextRetryAt IS NOT NULL
              AND e.nextRetryAt <= :now
              AND e.attemptCount < :maxAttempts
            ORDER BY e.nextRetryAt ASC
            """)
    List<EmailLog> findEligibleRetries(
            @Param("status") EmailDeliveryStatus status,
            @Param("now") Instant now,
            @Param("maxAttempts") int maxAttempts
    );
}
