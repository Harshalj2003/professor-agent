package com.professor.agent.model.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DownloadRequest {
    private String downloadUrl;
    private String title;
    private String intent;
    private String moduleId;
    private Map<String, Object> metadata;
}
