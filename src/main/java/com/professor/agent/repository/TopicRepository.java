package com.professor.agent.repository;

import com.professor.agent.model.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;
import java.util.Optional;

@Repository
public interface TopicRepository extends JpaRepository<Topic, UUID> {
    List<Topic> findByChapterIdOrderBySequenceOrderAsc(UUID chapterId);
    Optional<Topic> findByTopicId(String topicId);
}
