package com.professor.agent.repository;

import com.professor.agent.model.entity.StudentSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.Optional;
import java.util.List;

@Repository
public interface StudentSessionRepository extends JpaRepository<StudentSession, UUID> {
    Optional<StudentSession> findByStudentIdAndSubjectId(UUID studentId, UUID subjectId);
    List<StudentSession> findByStudentId(UUID studentId);
}
