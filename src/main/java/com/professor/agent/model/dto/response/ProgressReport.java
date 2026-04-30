package com.professor.agent.model.dto.response;

import com.professor.agent.model.entity.StudentTopicScore;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ProgressReport {
    private String curriculumId;
    private String bookTitle;
    private int totalTopics;
    private int completedTopics;
    private int overallScore;
    private String gradeLabel;
    private LocalDateTime startedAt;
    private List<StudentTopicScore> topicScores;
}
