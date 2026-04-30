package com.professor.agent.model.dto.response;

import com.professor.agent.model.entity.StudentSession.SessionState;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TeachingResponse {
    private String response;
    private SessionState sessionState;
    private String checkQuestion;
    private java.util.UUID sessionId;
}
