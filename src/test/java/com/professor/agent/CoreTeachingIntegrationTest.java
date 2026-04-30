package com.professor.agent;

import com.professor.agent.model.entity.Subject;
import com.professor.agent.model.entity.StudentSession;
import com.professor.agent.repository.*;
import com.professor.agent.service.curriculum.CurriculumIngestionService;
import com.professor.agent.service.curriculum.TeachingOrchestrator;
import com.professor.agent.service.llm.LlmService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
public class CoreTeachingIntegrationTest {

    @Autowired
    private CurriculumIngestionService ingestionService;

    @Autowired
    private TeachingOrchestrator teachingOrchestrator;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private StudentSessionRepository sessionRepository;

    @MockBean
    private LlmService llmService;

    @Test
    @Transactional
    public void testFullIngestionAndTeachingTurn() {
        String mdContent = """
                ---
                subject: Test Subject
                author: Dr. Test
                ---
                # Module 1: Intro
                ## Chapter 1: Basics
                ### Topic: HelloWorld
                > topic_id: tp_01
                > difficulty: beginner
                
                This is a test topic content.
                """;

        // 1. Ingest
        Subject subject = ingestionService.ingestMarkdown(mdContent, "Test Subject");
        assertNotNull(subject.getId());
        assertEquals(1, subject.getModules().size());
        assertEquals("Module 1: Intro", subject.getModules().get(0).getTitle());

        // 2. Start Session
        UUID studentId = UUID.randomUUID();
        StudentSession session = StudentSession.builder()
                .studentId(studentId)
                .subject(subject)
                .sessionState(StudentSession.SessionState.IDLE)
                .startedAt(LocalDateTime.now())
                .lastActiveAt(LocalDateTime.now())
                .build();
        session = sessionRepository.save(session);

        // 3. First Teaching Turn
        when(llmService.teach(anyString(), anyString(), anyList())).thenReturn("Welcome to the course! Ready to start?");
        
        String response = teachingOrchestrator.teach(session, "Start");
        
        assertEquals("Welcome to the course! Ready to start?", response);
        assertEquals(StudentSession.SessionState.AWAITING_STUDENT_RESPONSE, session.getSessionState());
        assertNotNull(session.getCurrentTopic());
        assertEquals("HelloWorld", session.getCurrentTopic().getTitle());
    }
}
