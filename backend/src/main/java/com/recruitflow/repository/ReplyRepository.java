package com.recruitflow.repository;

import com.recruitflow.entity.Reply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReplyRepository extends JpaRepository<Reply, Long> {
    boolean existsByImapMessageId(String imapMessageId);
    List<Reply> findAllByOrderByReceivedAtDesc();
    List<Reply> findByEmailHistoryIdOrderByReceivedAtAsc(Long emailHistoryId);
}
