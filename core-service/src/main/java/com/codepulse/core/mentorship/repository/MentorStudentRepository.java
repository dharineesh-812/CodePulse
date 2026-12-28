package com.codepulse.core.mentorship.repository;

import com.codepulse.core.mentorship.entity.MentorStudent;
import com.codepulse.core.mentorship.entity.MentorshipStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MentorStudentRepository extends JpaRepository<MentorStudent, UUID> {

    Optional<MentorStudent> findFirstByStudent_IdAndStatus(UUID studentId, MentorshipStatus status);

    Optional<MentorStudent> findFirstByStudent_IdOrderByRequestedAtDesc(UUID studentId);

    boolean existsByStudent_IdAndStatus(UUID studentId, MentorshipStatus status);

    boolean existsByMentorUserIdAndStudent_IdAndStatus(
            String mentorUserId,
            UUID studentId,
            MentorshipStatus status
    );

    Optional<MentorStudent> findByMentorUserIdAndStudent_IdAndStatus(
            String mentorUserId,
            UUID studentId,
            MentorshipStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ms FROM MentorStudent ms JOIN FETCH ms.student WHERE ms.id = :id")
    Optional<MentorStudent> findByIdForUpdate(@Param("id") UUID id);

    @Query(
            value = "SELECT ms FROM MentorStudent ms JOIN FETCH ms.student WHERE ms.student.id = :studentId ORDER BY ms.requestedAt DESC",
            countQuery = "SELECT COUNT(ms) FROM MentorStudent ms WHERE ms.student.id = :studentId"
    )
    Page<MentorStudent> findHistoryByStudentId(@Param("studentId") UUID studentId, Pageable pageable);

    @Query(
            value = """
                    SELECT ms FROM MentorStudent ms JOIN FETCH ms.student
                    WHERE ms.mentorUserId = :mentorUserId AND ms.status = :status
                    ORDER BY ms.requestedAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(ms) FROM MentorStudent ms
                    WHERE ms.mentorUserId = :mentorUserId AND ms.status = :status
                    """
    )
    Page<MentorStudent> findByMentorUserIdAndStatus(
            @Param("mentorUserId") String mentorUserId,
            @Param("status") MentorshipStatus status,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT ms FROM MentorStudent ms JOIN FETCH ms.student s
                    WHERE ms.mentorUserId = :mentorUserId
                      AND ms.status = :status
                      AND (
                        :search = ''
                        OR LOWER(COALESCE(s.studentName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(s.leetcodeUsername) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                    ORDER BY ms.respondedAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(ms) FROM MentorStudent ms JOIN ms.student s
                    WHERE ms.mentorUserId = :mentorUserId
                      AND ms.status = :status
                      AND (
                        :search = ''
                        OR LOWER(COALESCE(s.studentName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                        OR LOWER(s.leetcodeUsername) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                    """
    )
    Page<MentorStudent> searchAssignedStudents(
            @Param("mentorUserId") String mentorUserId,
            @Param("status") MentorshipStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
