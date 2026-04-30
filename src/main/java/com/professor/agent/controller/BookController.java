package com.professor.agent.controller;

import com.professor.agent.model.dto.request.DownloadRequest;
import com.professor.agent.model.dto.response.BookResult;
import com.professor.agent.model.entity.Subject;
import com.professor.agent.repository.SubjectRepository;
import com.professor.agent.service.book.BookDiscoveryService;
import com.professor.agent.service.book.PdfDownloadService;
import com.professor.agent.service.book.PdfIntentClassifier;
import com.professor.agent.service.rag.PdfIngestionPipeline;
import com.professor.agent.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookDiscoveryService discoveryService;
    private final PdfDownloadService downloadService;
    private final PdfIntentClassifier intentClassifier;
    private final FileStorageService fileStorageService;
    private final PdfIngestionPipeline pdfIngestionPipeline;
    private final SubjectRepository subjectRepository;

    @GetMapping("/discover")
    public ResponseEntity<List<BookResult>> discover(@RequestParam String subject) {
        return ResponseEntity.ok(discoveryService.discover(subject));
    }

    @PostMapping("/download")
    public ResponseEntity<Map<String, String>> downloadAndIngest(@RequestBody DownloadRequest request) throws IOException {
        String fileName = downloadService.downloadPdf(request.getDownloadUrl());
        Subject subject = subjectRepository.save(Subject.builder()
                .name(request.getTitle())
                .author("Open Search")
                .build());

        pdfIngestionPipeline.ingestPdf(fileName, subject.getId(), request.getModuleId());
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Book ingested successfully");
        response.put("bookTitle", request.getTitle());
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/upload")
    public ResponseEntity<String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String fileName = fileStorageService.storeFile(file);
        String response = intentClassifier.extractMetadataAndAskIntent(fileName);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/intent")
    public ResponseEntity<String> classifyIntent(@RequestParam String fileName, @RequestParam String intentResponse) {
        return ResponseEntity.ok("Intent received and being processed.");
    }
}
