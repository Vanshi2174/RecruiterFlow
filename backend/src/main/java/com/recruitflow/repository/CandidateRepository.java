package com.recruitflow.repository;

import com.recruitflow.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    Optional<Candidate> findByCandidateKey(String candidateKey);
    Optional<Candidate> findByEmailIgnoreCase(String email);
    List<Candidate> findByActiveTrueOrderByCreatedAtDesc();
    List<Candidate> findAllByOrderByCreatedAtDesc();
}
