package com.professor.agent.controller;

import com.professor.agent.model.entity.Subject;
import com.professor.agent.service.curriculum.CurriculumIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/curriculum")
@RequiredArgsConstructor
public class CurriculumIngestionController {

    private final CurriculumIngestionService ingestionService;

    @PostMapping("/upload-md")
    public ResponseEntity<Subject> uploadMarkdown(@RequestParam("file") MultipartFile file, @RequestParam(value = "subjectName", required = false) String subjectName) throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        Subject subject = ingestionService.ingestMarkdown(content, subjectName);
        return ResponseEntity.ok(subject);
    }
}
