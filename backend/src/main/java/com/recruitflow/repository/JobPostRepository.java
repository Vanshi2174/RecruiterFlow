package com.recruitflow.repository;

import com.recruitflow.entity.JobPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface JobPostRepository extends JpaRepository<JobPost, Long> {
    Optional<JobPost> findByExternalPostHash(String externalPostHash);
    boolean existsByExternalPostHash(String externalPostHash);
    List<JobPost> findAllByOrderByDiscoveredAtDesc();
    long countByStatus(JobPost.Status status);

    @Query("""
        SELECT j FROM JobPost j
        WHERE (:status IS NULL OR j.status = :status)
          AND (:candidateId IS NULL OR j.candidate.id = :candidateId)
          AND (:fromDate IS NULL OR j.discoveredAt >= :fromDate)
          AND (:toDate IS NULL OR j.discoveredAt <= :toDate)
          AND (:query IS NULL OR :query = '' OR
               LOWER(j.jobRole) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(j.jobDescription) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(COALESCE(j.recruiterName, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(COALESCE(j.recruiterEmail, '')) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(COALESCE(j.companyName, '')) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY j.discoveredAt DESC
    """)
    List<JobPost> searchJobs(
            @Param("status") JobPost.Status status,
            @Param("candidateId") Long candidateId,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("query") String query
    );
}
