package com.professor.agent.service.curriculum;

import com.professor.agent.model.entity.*;
import com.professor.agent.model.entity.StudentSession.SessionState;
import com.professor.agent.repository.*;
import com.professor.agent.service.llm.LlmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CurriculumEngine {

    private final StudentSessionRepository sessionRepository;
    private final ModuleRepository moduleRepository;
    private final ChapterRepository chapterRepository;
    private final TopicRepository topicRepository;
    private final StudentTopicMemoryRepository topicMemoryRepository;
    private final SubjectRepository subjectRepository;
    private final LlmService llmService;

    public record AdvancementResult(boolean isModuleComplete, boolean isCurriculumComplete, String nextTopicTitle) {}
    public record StructureResult(String firstModuleId, String firstChapterId, String firstTopicId, int moduleCount, int totalTopics, String firstTopicTitle) {}

    @Transactional
    public Subject createSubjectFromBook(String title, String authors, String source) {
        return subjectRepository.save(Subject.builder()
                .name(title)
                .author(authors + " via " + source)
                .build());
    }

    @Transactional
    public StructureResult generateStructureFromBook(Subject subject, Path path) {
        String prompt = "Based on the book '" + subject.getName() + "', create a curriculum structure. Return JSON only: { 'modules': [...] }";
        String json = llmService.generateStructured(prompt);
        
        // In a real implementation, parse JSON and populate DB.
        // Mocking for now to satisfy Task 1 Tool return.
        com.professor.agent.model.entity.Module m = moduleRepository.save(com.professor.agent.model.entity.Module.builder().subject(subject).title("Module 1").sequenceOrder(1).build());
        Chapter c = chapterRepository.save(Chapter.builder().module(m).title("Chapter 1").sequenceOrder(1).build());
        Topic t = topicRepository.save(Topic.builder().chapter(c).title("Introduction").sequenceOrder(1).content("Content").build());

        return new StructureResult(m.getId().toString(), c.getId().toString(), t.getId().toString(), 1, 1, t.getTitle());
    }

    @Transactional
    public AdvancementResult advanceSession(StudentSession session) {
        Optional<Topic> next = findNextTopic(session);
        if (next.isPresent()) {
            Topic t = next.get();
            boolean moduleChanged = session.getCurrentModule() != null && !session.getCurrentModule().getId().equals(t.getChapter().getModule().getId());
            
            session.setCurrentTopic(t);
            session.setCurrentChapter(t.getChapter());
            session.setCurrentModule(t.getChapter().getModule());
            session.setSessionState(SessionState.TOPIC_INTRODUCTION);
            
            return new AdvancementResult(moduleChanged, false, t.getTitle());
        } else {
            session.setSessionState(SessionState.COMPLETE);
            return new AdvancementResult(false, true, "Course Complete");
        }
    }

    @Transactional
    public void startSession(StudentSession session) {
        if (session.getSessionState() == SessionState.IDLE) {
            moveToNextTopic(session);
        }
    }

    private void persistTopicMemory(StudentSession session, Topic topic,
                                   int attemptsNeeded, String analogyLevel,
                                   String studentFinalAnswer, int score) {
        StudentTopicMemory memory = StudentTopicMemory.builder()
            .studentId(session.getStudentId().toString())
            .topicId(topic.getId().toString())
            .curriculumId(session.getCurriculumId())
            .attemptsNeeded(attemptsNeeded)
            .analogyThatWorked(analogyLevel)
            .assessmentScore(score)
            .studentExplanation(studentFinalAnswer)
            .completedAt(LocalDateTime.now())
            .build();
        topicMemoryRepository.save(memory);
    }

    @Transactional
    public void completeTopicAssessment(StudentSession session, int score, String studentFinalAnswer) {
        if (score >= 6) {
            String analogyLevel = "Formal";
            if (session.getExplanationAttemptCount() == 1) analogyLevel = "Analogy";
            else if (session.getExplanationAttemptCount() == 2) analogyLevel = "Simple";
            else if (session.getExplanationAttemptCount() == 3) analogyLevel = "Visual";
            else if (session.getExplanationAttemptCount() >= 4) analogyLevel = "Story";
            
            persistTopicMemory(session, session.getCurrentTopic(), session.getExplanationAttemptCount(), analogyLevel, studentFinalAnswer, score);
            moveToNextTopic(session);
        } else {
            session.setSessionState(SessionState.CONCEPT_EXPLANATION);
            sessionRepository.save(session);
        }
    }

    @Transactional
    public void moveToNextTopic(StudentSession session) {
        Subject subject = session.getSubject();
        Optional<Topic> nextTopic = findNextTopic(session);
        
        if (nextTopic.isPresent()) {
            Topic topic = nextTopic.get();
            session.setCurrentTopic(topic);
            session.setCurrentChapter(topic.getChapter());
            session.setCurrentModule(topic.getChapter().getModule());
            session.setSessionState(SessionState.TOPIC_INTRODUCTION);
            session.setExplanationAttemptCount(0);
            session.setCurrentTopicScore(0);
            session.setLastActiveAt(LocalDateTime.now());
            sessionRepository.save(session);
        } else {
            session.setSessionState(SessionState.FINAL_EXAM);
            session.setLastActiveAt(LocalDateTime.now());
            sessionRepository.save(session);
        }
    }

    private Optional<Topic> findNextTopic(StudentSession session) {
        Subject subject = session.getSubject();
        if (subject == null) return Optional.empty();

        List<com.professor.agent.model.entity.Module> modules = moduleRepository.findBySubjectIdOrderBySequenceOrderAsc(subject.getId());
        
        com.professor.agent.model.entity.Module currentModule = session.getCurrentModule();
        int startModuleIdx = (currentModule == null) ? 0 : modules.indexOf(currentModule);
        if (startModuleIdx == -1) startModuleIdx = 0;

        for (int i = startModuleIdx; i < modules.size(); i++) {
            com.professor.agent.model.entity.Module mod = modules.get(i);
            List<Chapter> chapters = chapterRepository.findByModuleIdOrderBySequenceOrderAsc(mod.getId());
            
            Chapter currentChapter = (mod.equals(currentModule)) ? session.getCurrentChapter() : null;
            int startChapterIdx = (currentChapter == null) ? 0 : chapters.indexOf(currentChapter);
            if (startChapterIdx == -1) startChapterIdx = 0;

            for (int j = startChapterIdx; j < chapters.size(); j++) {
                Chapter ch = chapters.get(j);
                List<Topic> topics = topicRepository.findByChapterIdOrderBySequenceOrderAsc(ch.getId());
                
                Topic currentTopic = (ch.equals(session.getCurrentChapter())) ? session.getCurrentTopic() : null;
                int startTopicIdx = (currentTopic == null) ? 0 : topics.indexOf(currentTopic) + 1;
                
                if (startTopicIdx < topics.size()) {
                    return Optional.of(topics.get(startTopicIdx));
                }
            }
        }
        
        return Optional.empty();
    }

    @Transactional
    public void transition(StudentSession session, boolean understood) {
        SessionState currentState = session.getSessionState();
        switch (currentState) {
            case CONCEPT_EXPLANATION:
            case DOUBT_RESOLUTION:
                if (understood) {
                    session.setCurrentTopicScore(session.getCurrentTopicScore() + (session.getExplanationAttemptCount() == 0 ? 3 : (session.getExplanationAttemptCount() == 1 ? 2 : 1)));
                    session.setSessionState(SessionState.TOPIC_ASSESSMENT);
                } else {
                    session.setExplanationAttemptCount(session.getExplanationAttemptCount() + 1);
                    if (session.getExplanationAttemptCount() >= 5) {
                        moveToNextTopic(session);
                    } else {
                        session.setSessionState(SessionState.DOUBT_RESOLUTION);
                    }
                }
                break;
            default: break;
        }
        session.setLastActiveAt(LocalDateTime.now());
        sessionRepository.save(session);
    }
}
