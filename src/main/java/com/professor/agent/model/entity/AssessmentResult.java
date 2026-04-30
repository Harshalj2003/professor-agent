package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "assessment_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentResult {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "assessment_type")
    private String assessmentType; // TOPIC, MODULE, FINAL

    @Column(name = "scope_id")
    private String scopeId; // topic_id or module_id

    @Column(name = "assessment_score")
    private Integer score;

    @Column(name = "max_score")
    private Integer maxScore;

    @Column(columnDefinition = "TEXT")
    private String answers; // JSON string

    @Column(name = "taken_at")
    private LocalDateTime takenAt;
}
