package com.professor.agent.service.curriculum;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.professor.agent.model.entity.*;
import com.professor.agent.repository.AssessmentResultRepository;
import com.professor.agent.service.llm.LlmService;
import com.professor.agent.service.rag.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssessmentEngine {

    private final LlmService llmService;
    private final RagService ragService;
    private final AssessmentResultRepository assessmentResultRepository;
    private final ObjectMapper objectMapper;

    /**
     * Generates a topic assessment.
     */
    public List<AssessmentQuestion> generateTopicAssessment(Topic topic, int count) {
        // First, check if there are pre-authored assessments
        List<TopicAssessment> preAuthored = topic.getAssessments();
        List<AssessmentQuestion> questions = new ArrayList<>();

        for (TopicAssessment pa : preAuthored) {
            questions.add(new AssessmentQuestion(
                    pa.getQuestionText(),
                    pa.getOptions() != null ? List.of(pa.getOptions().split("\\|")) : null,
                    pa.getCorrectAnswer(),
                    pa.getExplanation()
            ));
            if (questions.size() >= count) break;
        }

        if (questions.size() < count) {
            // Generate remainder with LLM
            int remaining = count - questions.size();
            String moduleId = topic.getChapter().getModule().getId().toString();
            String curriculumId = topic.getChapter().getModule().getSubject().getId().toString();
            String ragContext = ragService.retrieve(topic.getTitle(), moduleId, curriculumId, topic.getTitle(), topic.getChapter().getModule().getSubject().getName());
            
            String prompt = String.format("""
                    Based ONLY on the following curriculum material about '%s',
                    generate exactly %d multiple choice question(s).
                    
                    MATERIAL:
                    %s
                    
                    Return JSON array only. No other text. No markdown fences:
                    [
                      {
                        "question": "...",
                        "options": ["A) ...", "B) ...", "C) ...", "D) ..."],
                        "correct": "B",
                        "explanation": "..."
                      }
                    ]
                    """, topic.getTitle(), remaining, ragContext.isEmpty() ? topic.getContent() : ragContext);

            String response = llmService.generateStructured(prompt);
            try {
                List<AssessmentQuestion> generated = objectMapper.readValue(response, new TypeReference<>() {});
                questions.addAll(generated);
            } catch (Exception e) {
                log.error("Failed to generate questions via LLM", e);
            }
        }

        return questions;
    }

    public record AssessmentQuestion(String question, List<String> options, String correct, String explanation) {}

    /**
     * Scores an assessment and saves the result.
     */
    public AssessmentResult scoreAssessment(StudentSession session, String type, String scopeId, Map<String, String> answers, List<AssessmentQuestion> questions) {
        int score = 0;
        for (int i = 0; i < questions.size(); i++) {
            AssessmentQuestion q = questions.get(i);
            String studentAnswer = answers.getOrDefault(String.valueOf(i), "");
            
            if (q.options() != null && !q.options().isEmpty()) {
                // MCQ scoring
                if (studentAnswer.trim().toUpperCase().startsWith(q.correct().toUpperCase())) {
                    score++;
                }
            } else {
                // Short answer scoring - Section 11 says to use LLM
                // Simplified for now: exact match or use evaluator
            }
        }

        AssessmentResult result = AssessmentResult.builder()
                .studentId(session.getStudentId())
                .assessmentType(type)
                .scopeId(scopeId)
                .score(score)
                .maxScore(questions.size())
                .takenAt(LocalDateTime.now())
                .build();
        
        try {
            result.setAnswers(objectMapper.writeValueAsString(answers));
        } catch (Exception e) {
            log.error("Failed to serialize answers", e);
        }

        return assessmentResultRepository.save(result);
    }
}
