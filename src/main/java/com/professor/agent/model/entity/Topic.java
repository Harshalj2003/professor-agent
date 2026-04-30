package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "subject_topics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Topic {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id", nullable = false)
    private Chapter chapter;

    @Column(nullable = false)
    private String title;

    private String topicId; // from MD file topic_id

    private String difficulty;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "sequence_order")
    private Integer sequenceOrder;

    @Column(name = "needs_revision")
    @Builder.Default
    private Boolean needsRevision = false;

    @Column(columnDefinition = "TEXT")
    private String keywords;

    @Column(columnDefinition = "TEXT")
    private String prerequisites;

    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.List<TopicAssessment> assessments = new java.util.ArrayList<>();
}
