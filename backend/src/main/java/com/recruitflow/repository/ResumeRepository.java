package com.recruitflow.repository;

import com.recruitflow.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
    List<Resume> findAllByOrderByCreatedAtDesc();
    List<Resume> findByCandidateIdAndApprovalStatus(Long candidateId, Resume.ApprovalStatus status);
}
