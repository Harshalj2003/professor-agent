package com.professor.agent.repository;

import com.professor.agent.model.entity.StudentProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.Optional;
import java.util.List;

@Repository
public interface StudentProgressRepository extends JpaRepository<StudentProgress, UUID> {
    Optional<StudentProgress> findByStudentIdAndSubjectId(UUID studentId, UUID subjectId);
    List<StudentProgress> findByStudentId(UUID studentId);
}
