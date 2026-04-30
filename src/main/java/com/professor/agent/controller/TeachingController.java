package com.professor.agent.controller;

import com.professor.agent.model.dto.request.TeachingRequest;
import com.professor.agent.model.dto.response.TeachingResponse;
import com.professor.agent.model.entity.StudentSession;
import com.professor.agent.model.entity.Subject;
import com.professor.agent.repository.StudentSessionRepository;
import com.professor.agent.repository.SubjectRepository;
import com.professor.agent.service.curriculum.TeachingOrchestrator;
import com.professor.agent.service.ProgressEmitter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/teach")
@RequiredArgsConstructor
@Slf4j
public class TeachingController {

    private final TeachingOrchestrator teachingOrchestrator;
    private final StudentSessionRepository sessionRepository;
    private final SubjectRepository subjectRepository;
    private final ProgressEmitter progressEmitter;

    @GetMapping(value = "/progress/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> progressStream(@PathVariable String sessionId) {
        return progressEmitter.streamProgress(sessionId);
    }

    @GetMapping(value = "/stream/automated/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> automatedTeachingStream(@PathVariable String sessionId) {
        return progressEmitter.streamTeaching(sessionId);
    }

    @GetMapping(value = "/stream/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> streamTeaching(
            @PathVariable String sessionId,
            @RequestParam String message) {
        
        log.info("Streaming request for session: {}", sessionId);
        
        return teachingOrchestrator.handleStudentInputStreaming(sessionId, message)
                .map(token -> ServerSentEvent.builder(token).build())
                .concatWith(Flux.just(ServerSentEvent.builder("[DONE]").build()))
                .onErrorResume(e -> Flux.just(ServerSentEvent.builder("Professor Error: " + e.getMessage()).build()));
    }

    @PostMapping
    public ResponseEntity<TeachingResponse> teach(@RequestBody TeachingRequest request) {
        StudentSession session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new RuntimeException("Session not found"));
        
        String response = teachingOrchestrator.teach(session, request.getMessage());
        
        return ResponseEntity.ok(TeachingResponse.builder()
                .response(response)
                .sessionState(session.getSessionState())
                .sessionId(session.getId())
                .build());
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<StudentSession> getSession(@PathVariable String sessionId) {
        try {
            UUID id = UUID.fromString(sessionId.replace("guest-", ""));
            java.util.Optional<StudentSession> session = sessionRepository.findById(id);
            if (session.isEmpty()) {
                session = sessionRepository.findAll().stream()
                        .filter(s -> id.equals(s.getStudentId()))
                        .findFirst();
            }
            
            return session.map(ResponseEntity::ok).orElseGet(() -> 
                ResponseEntity.ok(StudentSession.builder()
                    .sessionState(StudentSession.SessionState.IDLE)
                    .guest(true)
                    .build())
            );
        } catch (Exception e) {
            return ResponseEntity.ok(StudentSession.builder()
                    .sessionState(StudentSession.SessionState.IDLE)
                    .guest(true)
                    .build());
        }
    }
}
