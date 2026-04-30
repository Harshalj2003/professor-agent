package com.professor.agent.repository;

import com.professor.agent.model.entity.TopicAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;

@Repository
public interface TopicAssessmentRepository extends JpaRepository<TopicAssessment, UUID> {
    List<TopicAssessment> findByTopicId(UUID topicId);
}
