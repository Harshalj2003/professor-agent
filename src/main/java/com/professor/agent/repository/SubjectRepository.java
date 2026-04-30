package com.professor.agent.repository;

import com.professor.agent.model.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    java.util.Optional<Subject> findByName(String name);
}
