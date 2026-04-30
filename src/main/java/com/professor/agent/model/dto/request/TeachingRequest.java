package com.professor.agent.model.dto.request;

import lombok.Data;
import java.util.UUID;

@Data
public class TeachingRequest {
    private UUID sessionId;
    private String studentId;
    private String message;
}
