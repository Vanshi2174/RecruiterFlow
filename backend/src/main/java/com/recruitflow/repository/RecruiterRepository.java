package com.recruitflow.repository;

import com.recruitflow.entity.Recruiter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecruiterRepository extends JpaRepository<Recruiter, Long> {
    Optional<Recruiter> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByEmailVerifiedStatus(Recruiter.EmailVerificationStatus status);
    long countByOutreachStatus(Recruiter.OutreachStatus status);

    @Query("""
        SELECT r FROM Recruiter r
        WHERE (:outreachStatus IS NULL OR r.outreachStatus = :outreachStatus)
          AND (:verifiedStatus IS NULL OR r.emailVerifiedStatus = :verifiedStatus)
          AND (:query IS NULL OR :query = '' OR
               LOWER(r.name) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(r.email) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(COALESCE(r.companyName, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(COALESCE(r.jobRole, '')) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY r.discoveredAt DESC
    """)
    List<Recruiter> searchRecruiters(
            @Param("outreachStatus") Recruiter.OutreachStatus outreachStatus,
            @Param("verifiedStatus") Recruiter.EmailVerificationStatus verifiedStatus,
            @Param("query") String query
    );
}
