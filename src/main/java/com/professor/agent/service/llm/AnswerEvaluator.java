package com.professor.agent.service.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnswerEvaluator {

    private final LlmService llmService;
    private final ObjectMapper objectMapper;

    /**
     * Scores a student's short answer for an assessment.
     * Returns a JSON with score (0 or 1) and feedback.
     */
    public EvaluationResult evaluateShortAnswer(String question, String correctAnswer, String studentAnswer) {
        String prompt = String.format("""
                Question: %s
                Expected concept: %s
                Student answered: %s
                
                Does the student's answer capture the core concept?
                Respond with JSON only: {"score": 0 or 1, "feedback": "one encouraging sentence"}
                """, question, correctAnswer, studentAnswer);

        String response = llmService.evaluate(prompt);
        return parseEvaluation(response);
    }

    /**
     * Evaluates a student's response to a comprehension check question.
     * Returns true if understood, false otherwise.
     */
    public EvaluationResult evaluateComprehension(String question, String studentAnswer) {
        // Section 22.5: Ambiguous Comprehension Signal Handling
        if (studentAnswer == null || studentAnswer.trim().split("\\s+").length < 8) {
            return new EvaluationResult(0, "I'm glad it's clicking! Just to make sure — can you explain it back to me in your own words? Even one sentence is enough.", true);
        }

        String prompt = String.format("""
                The professor asked this comprehension check question: "%s"
                The student answered: "%s"
                
                Based on the student's answer, do they understand the concept being taught?
                Respond with JSON only: {"understood": true/false, "feedback": "one sentence feedback"}
                """, question, studentAnswer);

        String response = llmService.evaluate(prompt);
        try {
            JsonNode node = objectMapper.readTree(llmService.generateStructured(response));
            boolean understood = node.path("understood").asBoolean(false);
            return new EvaluationResult(understood ? 1 : 0, node.path("feedback").asText(""), false);
        } catch (Exception e) {
            log.error("Failed to parse comprehension evaluation", e);
            return new EvaluationResult(0, "I couldn't quite evaluate that. Let's try again.", false);
        }
    }

    private EvaluationResult parseEvaluation(String response) {
        try {
            JsonNode node = objectMapper.readTree(sanitize(response));
            return new EvaluationResult(
                    node.path("score").asInt(0),
                    node.path("feedback").asText("Keep studying!"),
                    false
            );
        } catch (Exception e) {
            log.error("Failed to parse short answer evaluation", e);
            return new EvaluationResult(0, "I couldn't quite evaluate that. Let's try again.", false);
        }
    }

    private String sanitize(String response) {
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start != -1 && end != -1 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }

    public record EvaluationResult(int score, String feedback, boolean needsElaboration) {}
}
