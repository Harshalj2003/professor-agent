package com.professor.agent.service;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Sinks;
import reactor.core.publisher.Flux;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProgressEmitter {
    
    private final Map<String, Sinks.Many<String>> progressSinks = new ConcurrentHashMap<>();
    private final Map<String, Sinks.Many<String>> teachingSinks = new ConcurrentHashMap<>();
    
    public void registerProgress(String sessionId) {
        progressSinks.put(sessionId, Sinks.many().multicast().onBackpressureBuffer());
    }

    public void registerTeaching(String sessionId) {
        teachingSinks.put(sessionId, Sinks.many().multicast().onBackpressureBuffer());
    }
    
    public void emit(String sessionId, String message) {
        Sinks.Many<String> sink = progressSinks.get(sessionId);
        if (sink != null) sink.tryEmitNext(message);
    }

    public void emitTeachingMessage(String sessionId, String message) {
        // First signal ingestion complete on progress channel
        emit(sessionId, "INGESTION_COMPLETE");
        
        Sinks.Many<String> sink = teachingSinks.get(sessionId);
        if (sink != null) {
            // Natural typing effect simulation
            sink.tryEmitNext(message);
        }
    }
    
    public void complete(String sessionId) {
        Sinks.Many<String> ps = progressSinks.remove(sessionId);
        if (ps != null) ps.tryEmitComplete();
        
        Sinks.Many<String> ts = teachingSinks.remove(sessionId);
        if (ts != null) ts.tryEmitComplete();
    }
    
    public Flux<String> streamProgress(String sessionId) {
        registerProgress(sessionId);
        return progressSinks.get(sessionId).asFlux();
    }

    public Flux<String> streamTeaching(String sessionId) {
        registerTeaching(sessionId);
        return teachingSinks.get(sessionId).asFlux();
    }
}
