package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
import java.io.Serializable;

@Entity
@Table(name = "student_topic_scores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(StudentTopicScore.StudentTopicId.class)
public class StudentTopicScore {

    @Id
    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(name = "topic_score")
    private Integer score;
    private Integer attempts;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StudentTopicId implements Serializable {
        private UUID studentId;
        private UUID topic;
    }
}
