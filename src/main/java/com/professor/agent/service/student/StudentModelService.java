package com.professor.agent.service.student;

import com.professor.agent.model.dto.response.ProgressReport;
import com.professor.agent.model.entity.*;
import com.professor.agent.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentModelService {

    private final StudentTopicScoreRepository topicScoreRepository;
    private final StudentProgressRepository progressRepository;
    private final AssessmentResultRepository assessmentResultRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;

    @Transactional
    public void updateTopicScore(StudentSession session, int assessmentScore) {
        Topic topic = session.getCurrentTopic();
        UUID studentId = session.getStudentId();

        StudentTopicScore topicScore = topicScoreRepository.findByStudentIdAndTopicId(studentId, topic.getId())
                .orElse(StudentTopicScore.builder()
                        .studentId(studentId)
                        .topic(topic)
                        .attempts(0)
                        .score(0)
                        .build());

        topicScore.setAttempts(topicScore.getAttempts() + 1);
        
        // Scoring rubric - Section 12
        int baseScore = 0;
        if (session.getExplanationAttemptCount() == 0) baseScore = 3;
        else if (session.getExplanationAttemptCount() == 1) baseScore = 2;
        else baseScore = 1;

        int bonus = 0;
        if (assessmentScore >= 8) bonus = 2;
        else if (assessmentScore >= 6) bonus = 1;

        topicScore.setScore(baseScore + bonus);
        topicScore.setCompletedAt(LocalDateTime.now());
        topicScoreRepository.save(topicScore);

        updateOverallProgress(studentId, session.getSubject());
    }

    @Transactional
    public void recordTopicComprehension(UUID studentId, UUID topicId, int attemptNumber) {
        StudentTopicScore topicScore = topicScoreRepository.findByStudentIdAndTopicId(studentId, topicId)
                .orElse(StudentTopicScore.builder()
                        .studentId(studentId)
                        .topic(topicRepository.findById(topicId).orElseThrow())
                        .attempts(0)
                        .score(0)
                        .build());

        topicScore.setAttempts(attemptNumber);
        
        int score = 0;
        if (attemptNumber == 1) score = 3;
        else if (attemptNumber == 2) score = 2;
        else score = 1;

        topicScore.setScore(score);
        topicScore.setCompletedAt(LocalDateTime.now());
        topicScoreRepository.save(topicScore);
    }

    @Transactional
    public void updateOverallProgress(UUID studentId, Subject subject) {
        StudentProgress progress = progressRepository.findByStudentIdAndSubjectId(studentId, subject.getId())
                .orElse(StudentProgress.builder()
                        .studentId(studentId)
                        .subject(subject)
                        .startedAt(LocalDateTime.now())
                        .overallScore(0)
                        .subjectCompleted(false)
                        .build());

        List<StudentTopicScore> topicScores = topicScoreRepository.findByStudentId(studentId);
        // filter by subject topics
        int totalScore = topicScores.stream()
                .filter(ts -> ts.getTopic().getChapter().getModule().getSubject().getId().equals(subject.getId()))
                .mapToInt(StudentTopicScore::getScore)
                .sum();
        
        progress.setOverallScore(totalScore);
        progressRepository.save(progress);
    }

    public String getGradeLabel(int score) {
        if (score >= 85) return "Excellent mastery";
        if (score >= 70) return "Good understanding";
        if (score >= 55) return "Adequate — review flagged topics";
        if (score >= 40) return "Needs revision";
        return "Recommend restarting the module";
    }

    public ProgressReport getProgressReport(String studentId, String curriculumId) {
        UUID studentUuid = UUID.fromString(studentId);
        UUID subjectUuid = UUID.fromString(curriculumId);

        StudentProgress progress = progressRepository.findByStudentIdAndSubjectId(studentUuid, subjectUuid)
                .orElse(null);

        List<StudentTopicScore> allScores = topicScoreRepository.findByStudentId(studentUuid);
        List<StudentTopicScore> curriculumScores = allScores.stream()
                .filter(s -> s.getTopic().getChapter().getModule().getSubject().getId().equals(subjectUuid))
                .collect(Collectors.toList());

        int completedTopics = (int) curriculumScores.stream()
                .filter(s -> s.getScore() != null && s.getScore() >= 6)
                .count();

        Subject subject = subjectRepository.findById(subjectUuid).orElse(null);
        int totalTopics = 0;
        if (subject != null && subject.getModules() != null) {
            for (com.professor.agent.model.entity.Module m : subject.getModules()) {
                if (m.getChapters() != null) {
                    for (Chapter c : m.getChapters()) {
                        if (c.getTopics() != null) {
                            totalTopics += c.getTopics().size();
                        }
                    }
                }
            }
        }

        int overallScore = 0;
        if (totalTopics > 0) {
            overallScore = (int) (((double) completedTopics / totalTopics) * 100);
        }

        String bookTitle = "General Knowledge";
        if (progress != null && progress.getBookTitle() != null) {
            bookTitle = progress.getBookTitle();
        } else if (subject != null) {
            bookTitle = subject.getName();
        }

        return ProgressReport.builder()
                .curriculumId(curriculumId)
                .bookTitle(bookTitle)
                .totalTopics(totalTopics)
                .completedTopics(completedTopics)
                .overallScore(overallScore)
                .gradeLabel(getGradeLabel(overallScore))
                .startedAt(progress != null ? progress.getStartedAt() : LocalDateTime.now())
                .topicScores(curriculumScores)
                .build();
    }
}
