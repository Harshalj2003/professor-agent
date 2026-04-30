package com.professor.agent.repository;

import com.professor.agent.model.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, UUID> {
    List<Chapter> findByModuleIdOrderBySequenceOrderAsc(UUID moduleId);
}
