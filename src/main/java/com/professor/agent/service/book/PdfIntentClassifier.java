package com.professor.agent.service.book;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.professor.agent.service.llm.LlmService;
import com.professor.agent.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

import java.nio.file.Path;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfIntentClassifier {

    private final LlmService llmService;
    private final FileStorageService fileStorageService;
    private final ObjectMapper objectMapper;

    /**
     * Extracts metadata from a PDF file using LLM.
     */
    public String extractMetadataAndAskIntent(String fileName) {
        Path path = fileStorageService.getStorageLocation().resolve(fileName);
        PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(path));
        
        // Read only first few pages (simplified: just first 2000 chars)
        String content = reader.get().stream()
                .limit(5) // first 5 pages
                .map(doc -> doc.getText())
                .reduce("", (a, b) -> a + b);
        
        String snippet = content.length() > 2000 ? content.substring(0, 2000) : content;
        
        String prompt = String.format("""
                Extract metadata from this book's opening pages.
                Respond with JSON only:
                {"title":"...","authors":["..."],"subject":"...","difficulty_level":"beginner|intermediate|advanced"}
                CONTENT: %s
                """, snippet);

        String jsonResult = llmService.generateStructured(prompt);
        try {
            JsonNode node = objectMapper.readTree(jsonResult);
            String title = node.path("title").asText("Unknown Title");
            String subject = node.path("subject").asText("Unknown Subject");
            
            return String.format("I've received your PDF — '%s' (detected subject: %s). " +
                                 "What would you like to do with this? " +
                                 "1) Explain a specific topic from this book, " +
                                 "2) Use this book as the textbook for a new full course, " +
                                 "3) Add this book as a reference alongside my current curriculum", 
                                 title, subject);
        } catch (Exception e) {
            log.error("Failed to parse PDF metadata", e);
            return "I've received your PDF, but I couldn't extract the title. What would you like to do with it? (Explain topic / Build course / Add as reference)";
        }
    }
}
