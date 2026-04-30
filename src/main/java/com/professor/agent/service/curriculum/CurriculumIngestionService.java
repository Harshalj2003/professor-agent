package com.professor.agent.service.curriculum;

import com.professor.agent.model.entity.Subject;
import com.professor.agent.repository.*;
import com.professor.agent.service.rag.MarkdownChunker;
import com.professor.agent.service.rag.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CurriculumIngestionService {

    private final CurriculumParser parser;
    private final MarkdownChunker chunker;
    private final RagService ragService;
    private final SubjectRepository subjectRepository;
    private final ModuleRepository moduleRepository;
    private final ChapterRepository chapterRepository;
    private final TopicRepository topicRepository;
    private final TopicAssessmentRepository assessmentRepository;

    @Transactional
    public Subject ingestMarkdown(String content, String subjectName) {
        log.info("Starting ingestion for subject: {}", subjectName);
        
        // 1. Parse MD into entity tree
        Subject subject = parser.parse(content, subjectName);
        
        // 2. Save Subject hierarchy
        // cascade = ALL should handle modules, chapters, topics, assessments
        subject = subjectRepository.save(subject);
        
        // 3. Chunk and embed for RAG
        List<Document> chunks = chunker.chunk(subject);
        ragService.ingest(chunks);
        
        log.info("Ingestion completed for subject: {}. Chunks ingested: {}", subject.getName(), chunks.size());
        
        return subject;
    }
}
