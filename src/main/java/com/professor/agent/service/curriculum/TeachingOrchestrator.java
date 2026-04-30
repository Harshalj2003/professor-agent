package com.professor.agent.service.curriculum;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.professor.agent.model.entity.*;
import com.professor.agent.model.entity.StudentSession.SessionState;
import com.professor.agent.model.dto.response.BookResult;
import com.professor.agent.repository.SessionMessageRepository;
import com.professor.agent.repository.StudentSessionRepository;
import com.professor.agent.repository.SubjectRepository;
import com.professor.agent.service.llm.LlmService;
import com.professor.agent.service.llm.ProfessorPersonaBuilder;
import com.professor.agent.service.ProgressEmitter;
import com.professor.agent.tools.ProfessorTools;
import com.professor.agent.tools.ProfessorToolsFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeachingOrchestrator {

    private final LlmService llmService;
    private final ProfessorPersonaBuilder personaBuilder;
    private final ProfessorToolsFactory toolsFactory;
    private final StudentSessionRepository sessionRepo;
    private final SessionMessageRepository messageRepo;
    private final SubjectRepository subjectRepository;
    private final ProgressEmitter progressEmitter;

    @Transactional
    public String teach(StudentSession session, String studentMessage) {
        return handleStudentInputStreaming(session.getId().toString(), studentMessage)
                .collectList().map(list -> String.join("", list)).block();
    }

    public Flux<String> handleStudentInputStreaming(String sessionId, String studentMessage) {
        try {
            StudentSession session = findSessionById(sessionId);
            String input = (studentMessage != null) ? studentMessage.trim() : "";

            // 1. HARD OVERRIDE: Book Selection (Absolute Pre-emption)
            if (session.getSessionState() == SessionState.AWAITING_BOOK_SELECTION && input.matches("\\d+")) {
                return handleDeterministicBookSelection(session, input);
            }

            saveMessage(session, "user", studentMessage);
            ProfessorTools tools = toolsFactory.forSession(session.getId().toString());

            // 2. INTENT DETECTION (Tool vs Talk)
            StudentIntent intent = detectIntent(session, input);
            
            String toolResult = null;
            if (intent == StudentIntent.BOOK_SEARCH) {
                toolResult = tools.search_books(input);
                // REFRESH: Reload session to catch the state change to AWAITING_BOOK_SELECTION
                session = sessionRepo.findById(session.getId()).orElse(session);
            }

            // 3. FINAL PROMPT (Hiding internal state)
            Map<String, String> context = new HashMap<>();
            context.put("subject_name", session.getSubject().getName());
            context.put("student_id", session.getStudentId().toString());
            context.put("curriculum_id", session.getCurriculumId() != null ? session.getCurriculumId() : "guest");
            context.put("book_title", session.getBookTitle() != null ? session.getBookTitle() : "Initial Discovery");
            context.put("rag_context", toolResult != null ? toolResult : "Explain the current topic or guide the student.");

            String systemPrompt = personaBuilder.build(context);
            List<Message> history = loadHistory(session);

            final StudentSession sessionFinal = session;
            StringBuilder fullResponse = new StringBuilder();
            return llmService.teachStream(systemPrompt, studentMessage, history)
                    .map(this::preserveSpaces)
                    .doOnNext(fullResponse::append)
                    .doOnComplete(() -> {
                        try {
                            String clean = fullResponse.toString().replace("\u00A0", " ");
                            saveMessage(sessionFinal, "assistant", clean);
                            sessionFinal.setLastActiveAt(LocalDateTime.now());
                            sessionRepo.save(sessionFinal);
                        } catch (Exception ignored) {}
                    });

        } catch (Exception e) {
            log.error("Streaming error", e);
            return Flux.just("Professor Error: " + e.getMessage());
        }
    }

    private StudentIntent detectIntent(StudentSession session, String input) {
        String lower = input.toLowerCase();
        if (lower.contains("find") || lower.contains("book") || lower.contains("search")) return StudentIntent.BOOK_SEARCH;
        return StudentIntent.QUESTION;
    }

    private Flux<String> handleDeterministicBookSelection(StudentSession session, String input) {
        int num = Integer.parseInt(input.replaceAll("[^0-9]", ""));
        ProfessorTools tools = toolsFactory.forSession(session.getId().toString());
        String result = tools.select_book(num);
        return Flux.fromArray(result.split("(?<=\\s)|(?=\\s)"))
                .delayElements(Duration.ofMillis(30))
                .map(this::preserveSpaces)
                .doOnComplete(() -> saveMessage(session, "assistant", result));
    }

    private String preserveSpaces(String token) {
        if (token == null) return "";
        if (token.startsWith(" ")) return "\u00A0" + token.substring(1);
        return token;
    }

    private StudentSession findSessionById(String sid) {
        try {
            UUID uuid = UUID.fromString(sid);
            return sessionRepo.findById(uuid).orElseGet(() -> getOrCreateGuest(uuid));
        } catch (Exception e) {
            return sessionRepo.findAll().stream().filter(s -> s.getGuest()).findFirst().orElseGet(() -> getOrCreateGuest(UUID.randomUUID()));
        }
    }

    private StudentSession getOrCreateGuest(UUID id) {
        Subject general = subjectRepository.findByName("Initial Discovery").orElseGet(() -> 
            subjectRepository.save(Subject.builder().name("Initial Discovery").author("Professor").build()));
        return sessionRepo.save(StudentSession.builder().id(id).studentId(id).subject(general).sessionState(SessionState.IDLE).guest(true).startedAt(LocalDateTime.now()).build());
    }

    private List<Message> loadHistory(StudentSession session) {
        return messageRepo.findBySessionIdOrderByCreatedAtAsc(session.getId()).stream()
                .map(m -> "user".equals(m.getRole()) ? new UserMessage(m.getContent()) : new AssistantMessage(m.getContent()))
                .collect(Collectors.toList());
    }

    private void saveMessage(StudentSession session, String role, String content) {
        messageRepo.save(SessionMessage.builder().session(session).role(role).content(content).createdAt(LocalDateTime.now()).build());
    }
}
