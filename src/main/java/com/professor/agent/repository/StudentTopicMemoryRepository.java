package com.professor.agent.repository;

import com.professor.agent.model.entity.StudentTopicMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StudentTopicMemoryRepository extends JpaRepository<StudentTopicMemory, UUID> {
    List<StudentTopicMemory> findByStudentIdAndCurriculumId(String studentId, String curriculumId);
}
