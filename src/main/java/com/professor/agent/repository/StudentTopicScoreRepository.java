package com.professor.agent.repository;

import com.professor.agent.model.entity.StudentTopicScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentTopicScoreRepository extends JpaRepository<StudentTopicScore, StudentTopicScore.StudentTopicId> {
    List<StudentTopicScore> findByStudentId(UUID studentId);
    Optional<StudentTopicScore> findByStudentIdAndTopicId(UUID studentId, UUID topicId);
}
