package com.recruitflow.repository;

import com.recruitflow.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {
    List<SearchHistory> findTop20ByOrderByStartedAtDesc();
    List<SearchHistory> findByCandidateIdOrderByStartedAtDesc(Long candidateId);
}
