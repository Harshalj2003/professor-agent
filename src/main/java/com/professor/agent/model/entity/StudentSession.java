package com.professor.agent.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import com.professor.agent.model.dto.response.BookResult;

@Entity
@Table(name = "student_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_module_id")
    private Module currentModule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_chapter_id")
    private Chapter currentChapter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_topic_id")
    private Topic currentTopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_state")
    private SessionState sessionState;

    @Column(name = "explanation_attempt_count")
    @Builder.Default
    private Integer explanationAttemptCount = 0;

    @Column(name = "current_topic_score")
    @Builder.Default
    private Integer currentTopicScore = 0;

    @Column(name = "consecutive_correct")
    @Builder.Default
    private Integer consecutiveCorrect = 0;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "last_active_at")
    private LocalDateTime lastActiveAt;

    @Column(name = "is_guest")
    @Builder.Default
    private Boolean guest = false;

    @Column(name = "curriculum_id")
    private String curriculumId; // UUID of Subject entity as String

    @Column(name = "book_title")
    private String bookTitle;

    @Column(name = "book_source")
    private String bookSource; // "OpenStax", "OpenLibrary", or "Upload"

    @Column(name = "book_download_url")
    private String bookDownloadUrl;

    @Column(name = "pending_books_json", columnDefinition = "TEXT")
    private String pendingBooksJson;

    public enum SessionState {
        IDLE,
        SEARCHING_BOOKS,
        AWAITING_BOOK_SELECTION,
        INGESTING,
        TEACHING,
        REMEDIATING,
        AWAITING_QUIZ_ANSWER,
        COURSE_COMPLETE,
        ERROR,
        TOPIC_INTRODUCTION,
        CONCEPT_EXPLANATION,
        AWAITING_STUDENT_RESPONSE,
        DOUBT_RESOLUTION,
        TOPIC_ASSESSMENT,
        AWAITING_ASSESSMENT_ANSWER,
        MODULE_TEST,
        AWAITING_MODULE_TEST_ANSWER,
        FINAL_EXAM,
        AWAITING_FINAL_ANSWER,
        AWAITING_INTENT_CHOICE,
        AWAITING_BOOK_ACTION,
        COMPLETE
    }
}
