package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "student_topic_memory")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentTopicMemory {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "student_id")
    private String studentId;

    @Column(name = "topic_id")
    private String topicId;

    @Column(name = "curriculum_id")
    private String curriculumId;

    @Column(name = "attempts_needed")
    private int attemptsNeeded;

    @Column(name = "analogy_that_worked")
    private String analogyThatWorked;

    @Column(name = "assessment_score")
    private int assessmentScore;

    @Column(name = "struggled_concepts", columnDefinition = "TEXT")
    private String struggledConcepts;

    @Column(name = "grasped_concepts", columnDefinition = "TEXT")
    private String graspedConcepts;

    @Column(name = "student_explanation", columnDefinition = "TEXT")
    private String studentExplanation;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
