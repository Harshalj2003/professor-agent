package com.professor.agent.service.rag;

import com.professor.agent.service.llm.LlmService;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    private final VectorStore vectorStore;
    private final LlmService llmService;

    @Value("${agent.rag.top-k:5}")
    private int topK;

    @Value("${agent.rag.similarity-threshold:0.68}")
    private double similarityThreshold;

    public RagService(VectorStore vectorStore, LlmService llmService) {
        this.vectorStore = vectorStore;
        this.llmService = llmService;
    }

    /**
     * Ingests documents into the vector store.
     */
    public void ingest(List<Document> documents) {
        vectorStore.add(documents);
    }

    private String rewriteQueryForRetrieval(String rawQuery, 
                                           String topicTitle,
                                           String subjectName) {
        String prompt = """
          You are a search query optimizer for an educational RAG system.
          Convert the student's natural language question into an optimal 
          semantic search query that will find the most relevant textbook content.
          
          Subject: %s
          Current topic: %s
          Student's question: %s
          
          Rules:
          - Extract the core technical concept being asked about
          - Use domain-specific terminology from the subject
          - Remove filler words (how, what, can you explain, I don't understand)
          - Output only the optimized query, nothing else
          - Keep it under 20 words
          """.formatted(subjectName, topicTitle, rawQuery);
          
        return llmService.evaluate(prompt).trim();
    }

    /**
     * Retrieves relevant chunks from the vector store for a specific module and curriculum.
     */
    public String retrieve(String rawQuery, String moduleId, String curriculumId, String topicTitle, String subjectName) {
        List<Document> docs = retrieveDocuments(rawQuery, moduleId, curriculumId, this.topK, topicTitle, subjectName);
        if (docs.isEmpty()) return "";
        return docs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    public List<Document> retrieveDocuments(String rawQuery, String moduleId, String curriculumId, int topK, String topicTitle, String subjectName) {
        String optimizedQuery = rewriteQueryForRetrieval(rawQuery, topicTitle, subjectName);
        log.debug("Query rewritten: '{}' -> '{}'", rawQuery, optimizedQuery);

        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression filterExpression;
        if (moduleId != null && !moduleId.isEmpty() && !"0".equals(moduleId)) {
            filterExpression = b.and(
                    b.eq("module_id", moduleId),
                    b.eq("curriculum_id", curriculumId)
            ).build();
        } else {
            filterExpression = b.eq("curriculum_id", curriculumId).build();
        }

        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(optimizedQuery)
                        .topK(topK)
                        .similarityThreshold(similarityThreshold)
                        .filterExpression(filterExpression)
                        .build()
        );
    }
}
