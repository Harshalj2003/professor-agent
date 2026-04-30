package com.professor.agent.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookResult {
    private String title;
    private String authors;  
    private int year;
    private String description;
    private String downloadUrl;
    private String previewUrl;  
    private String thumbnailUrl;
    private String source;
    private boolean curriculumGrade;
}
