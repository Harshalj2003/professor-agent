package com.professor.agent.service.rag;

import com.professor.agent.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfIngestionPipeline {

    private final RagService ragService;
    private final FileStorageService fileStorageService;

    public enum Intent { BUILD_CURRICULUM, ADD_AS_REFERENCE }

    /**
     * Ingests a PDF file into the vector store.
     */
    public int ingest(Path path, Intent intent, String moduleId, Map<String, String> extraMetadata) {
        PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(path));
        
        List<Document> documents = reader.get();
        
        // Split into chunks of 300-800 tokens with 10-15% overlap
        TokenTextSplitter splitter = new TokenTextSplitter(500, 50, 5, 1000, true);
        List<Document> chunks = splitter.apply(documents);
        
        // Add metadata to every chunk
        for (Document chunk : chunks) {
            Map<String, Object> metadata = chunk.getMetadata();
            metadata.put("source_type", "pdf_book");
            metadata.put("source_id", path.getFileName().toString());
            metadata.putAll(extraMetadata);
            if (moduleId != null) {
                metadata.put("module_id", moduleId);
            }
        }
        
        ragService.ingest(chunks);
        log.info("Ingested PDF {} into vector store. Chunks: {}", path, chunks.size());
        return chunks.size();
    }

    /**
     * Legacy method for backward compatibility.
     */
    public void ingestPdf(String fileName, UUID subjectId, String moduleId) {
        Path path = fileStorageService.getStorageLocation().resolve(fileName);
        ingest(path, Intent.BUILD_CURRICULUM, moduleId, Map.of(
            "subject_id", subjectId.toString(),
            "curriculum_id", subjectId.toString()
        ));
    }
}
