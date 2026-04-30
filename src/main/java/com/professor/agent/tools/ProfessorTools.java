package com.professor.agent.tools;

import com.professor.agent.model.entity.*;
import com.professor.agent.model.entity.StudentSession.SessionState;
import com.professor.agent.model.dto.response.BookResult;
import com.professor.agent.service.book.BookDiscoveryService;
import com.professor.agent.service.book.PdfDownloadService;
import com.professor.agent.service.rag.PdfIngestionPipeline;
import com.professor.agent.service.curriculum.CurriculumEngine;
import com.professor.agent.service.student.StudentModelService;
import com.professor.agent.service.ProgressEmitter;
import com.professor.agent.repository.*;
import com.professor.agent.service.llm.ProfessorPersonaBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Component @RequiredArgsConstructor @Slf4j
public class ProfessorTools {

    private final BookDiscoveryService bookDiscovery;
    private final PdfDownloadService pdfDownloader;
    private final PdfIngestionPipeline ingestionPipeline;
    private final CurriculumEngine curriculumEngine;
    private final StudentModelService studentModel;
    private final StudentSessionRepository sessionRepo;
    private final ModuleRepository moduleRepo;
    private final ChapterRepository chapterRepo;
    private final TopicRepository topicRepo;
    private final ObjectMapper objectMapper;
    private final ProgressEmitter progressEmitter;
    private final ProfessorPersonaBuilder personaBuilder;

    private String currentSessionId;
    
    public void setSessionId(String sessionId) {
        this.currentSessionId = sessionId;
    }

    public String search_books(String subject) {
        log.info("Agent Action: search_books({})", subject);
        try {
            List<BookResult> books = bookDiscovery.discover(subject);
            if (books.isEmpty()) return "No books found for: " + subject;
            
            StudentSession session = getSession();
            session.setPendingBooksJson(objectMapper.writeValueAsString(books));
            // CRITICAL FIX: Set state immediately when results are found
            session.setSessionState(SessionState.AWAITING_BOOK_SELECTION);
            sessionRepo.save(session);
            
            StringBuilder sb = new StringBuilder("I found these textbooks on " + subject + ". Which one shall we use?\n\n");
            for (int i = 0; i < books.size(); i++) {
                BookResult b = books.get(i);
                sb.append(i + 1).append(". **").append(b.getTitle()).append("**\n");
                sb.append("   By: ").append(b.getAuthors()).append(" | Source: ").append(b.getSource()).append("\n\n");
            }
            sb.append("Reply with the number to begin.");
            return sb.toString();
        } catch (Exception e) { return "Search failed: " + e.getMessage(); }
    }

    public String select_book(int number) {
        log.info("Agent Action: select_book({})", number);
        try {
            StudentSession session = getSession();
            if (session.getPendingBooksJson() == null) return "No results to select from.";
            
            List<BookResult> books = objectMapper.readValue(session.getPendingBooksJson(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BookResult.class));
            
            if (number < 1 || number > books.size()) return "Invalid number.";
            
            BookResult selected = books.get(number - 1);
            
            session.setSessionState(SessionState.INGESTING);
            session.setBookTitle(selected.getTitle());
            session.setBookSource(selected.getSource());
            session.setBookDownloadUrl(selected.getDownloadUrl());
            session.setPendingBooksJson(null);
            sessionRepo.save(session);
            
            CompletableFuture.runAsync(() -> {
                try {
                    progressEmitter.emit(currentSessionId, "📥 Downloading: " + selected.getTitle() + "\n");
                    var dl = pdfDownloader.download(selected.getDownloadUrl(), selected.getTitle());
                    
                    progressEmitter.emit(currentSessionId, "✓ Download complete. 🔍 Indexing chapters...\n");
                    var subject = curriculumEngine.createSubjectFromBook(selected.getTitle(), selected.getAuthors(), selected.getSource());
                    
                    session.setCurriculumId(subject.getId().toString());
                    session.setSubject(subject);
                    sessionRepo.save(session);
                    
                    int chunks = ingestionPipeline.ingest(dl.path(), PdfIngestionPipeline.Intent.BUILD_CURRICULUM, "mod_01",
                        Map.of("curriculum_id", subject.getId().toString(), "book_title", selected.getTitle()));
                    
                    progressEmitter.emit(currentSessionId, "🧠 Mastering content (" + chunks + " chunks)...\n");
                    var structure = curriculumEngine.generateStructureFromBook(subject, dl.path());
                    
                    session.setCurrentModule(moduleRepo.findById(UUID.fromString(structure.firstModuleId())).orElse(null));
                    session.setCurrentChapter(chapterRepo.findById(UUID.fromString(structure.firstChapterId())).orElse(null));
                    session.setCurrentTopic(topicRepo.findById(UUID.fromString(structure.firstTopicId())).orElse(null));
                    session.setSessionState(SessionState.TOPIC_INTRODUCTION);
                    sessionRepo.save(session);
                    
                    progressEmitter.emitTeachingMessage(currentSessionId, 
                        "Excellent choice! I've mastered **" + selected.getTitle() + "**. \n\n" +
                        "I am now an expert in this text. Let's begin our first lesson. Ready?");
                    
                } catch (Exception e) {
                    log.error("Ingestion failed", e);
                    session.setSessionState(SessionState.ERROR);
                    sessionRepo.save(session);
                    progressEmitter.emit(currentSessionId, "❌ Failed: " + e.getMessage());
                }
            });
            
            return "Master-indexing **" + selected.getTitle() + "** now. Check progress below.";
        } catch (Exception e) { return "Error: " + e.getMessage(); }
    }

    public String advance_topic() {
        try {
            StudentSession session = getSession();
            var adv = curriculumEngine.advanceSession(session);
            sessionRepo.save(session);
            return "Moving to: " + adv.nextTopicTitle();
        } catch (Exception e) { return "Failed to advance."; }
    }

    private StudentSession getSession() {
        UUID id;
        try { 
            id = UUID.fromString(currentSessionId); 
            return sessionRepo.findById(id).orElseThrow(() -> new RuntimeException("No session"));
        } catch (Exception e) {
            return sessionRepo.findAll().stream().filter(s -> s.getGuest()).findFirst().orElseThrow(() -> new RuntimeException("No guest session"));
        }
    }
}
