package com.professor.agent.tools;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component @RequiredArgsConstructor
public class ProfessorToolsFactory {
    
    private final ProfessorTools professorTools;
    
    public ProfessorTools forSession(String sessionId) {
        professorTools.setSessionId(sessionId);
        return professorTools;
    }
}
