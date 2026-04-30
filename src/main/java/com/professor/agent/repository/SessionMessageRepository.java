package com.professor.agent.repository;

import com.professor.agent.model.entity.SessionMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;

@Repository
public interface SessionMessageRepository extends JpaRepository<SessionMessage, UUID> {
    List<SessionMessage> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);
    List<SessionMessage> findBySessionIdOrderByCreatedAtDesc(UUID sessionId, Pageable pageable);
}
