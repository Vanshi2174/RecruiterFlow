package com.recruitflow.repository;

import com.recruitflow.entity.FollowUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowUpRepository extends JpaRepository<FollowUp, Long> {
    Optional<FollowUp> findByEmailHistoryIdAndSequenceNumber(Long emailHistoryId, int sequenceNumber);
    boolean existsByEmailHistoryIdAndSequenceNumber(Long emailHistoryId, int sequenceNumber);
    List<FollowUp> findAllByOrderByCreatedAtDesc();
    long countByStatus(FollowUp.Status status);
}
