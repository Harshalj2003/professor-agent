package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "student_progress")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "curriculum_id")
    private String curriculumId;

    @Column(name = "book_title")
    private String bookTitle;

    @Column(name = "total_topics")
    @Builder.Default
    private Integer totalTopics = 0;

    @Column(name = "completed_topics")
    @Builder.Default
    private Integer completedTopics = 0;

    @Column(name = "overall_score")
    @Builder.Default
    private Integer overallScore = 0;

    @Column(name = "subject_completed")
    @Builder.Default
    private Boolean subjectCompleted = false;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
