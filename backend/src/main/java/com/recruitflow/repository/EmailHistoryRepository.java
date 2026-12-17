package com.recruitflow.repository;

import com.recruitflow.entity.EmailHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EmailHistoryRepository extends JpaRepository<EmailHistory, Long> {
    boolean existsByCandidateIdAndRecruiterEmailIgnoreCase(Long candidateId, String recruiterEmail);
    Optional<EmailHistory> findByCandidateIdAndRecruiterEmailIgnoreCase(Long candidateId, String recruiterEmail);
    List<EmailHistory> findByRecruiterEmailIgnoreCase(String recruiterEmail);
    List<EmailHistory> findAllByOrderByCreatedAtDesc();
    long countByStatus(EmailHistory.Status status);
    long countByRepliedTrue();

    @Query("SELECT COUNT(e) FROM EmailHistory e WHERE e.status = 'SENT' AND e.sentAt >= :since")
    long countSentSince(@Param("since") Instant since);

    @Query("""
        SELECT e FROM EmailHistory e
        WHERE e.status = 'SENT'
          AND e.replied = false
          AND e.followupCount = 0
          AND e.sentAt IS NOT NULL
          AND e.sentAt <= :cutoff
        ORDER BY e.sentAt ASC
    """)
    List<EmailHistory> findEligibleForFollowUp(@Param("cutoff") Instant cutoff);

    @Query("""
        SELECT MIN(e.sentAt) FROM EmailHistory e
        WHERE e.status = 'SENT' AND e.replied = false AND e.sentAt IS NOT NULL
    """)
    Optional<Instant> findOldestUnrepliedSentAt();

    @Query("""
        SELECT e FROM EmailHistory e
        WHERE (:candidateId IS NULL OR e.candidate.id = :candidateId)
          AND (:status IS NULL OR e.status = :status)
          AND (:fromDate IS NULL OR e.createdAt >= :fromDate)
          AND (:toDate IS NULL OR e.createdAt <= :toDate)
        ORDER BY e.createdAt DESC
    """)
    List<EmailHistory> filterHistory(
            @Param("candidateId") Long candidateId,
            @Param("status") EmailHistory.Status status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate
    );
}
