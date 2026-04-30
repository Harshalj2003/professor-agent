package com.professor.agent.repository;

import com.professor.agent.model.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;

@Repository
public interface ModuleRepository extends JpaRepository<Module, UUID> {
    List<Module> findBySubjectIdOrderBySequenceOrderAsc(UUID subjectId);
}
