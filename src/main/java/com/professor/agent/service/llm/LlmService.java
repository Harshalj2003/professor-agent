package com.professor.agent.service.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

@Service
public class LlmService {

    private final ChatClient teachingClient;
    private final EmbeddingModel embeddingModel;

    public LlmService(ChatClient teachingClient, 
                      @Qualifier("ollamaEmbeddingModel") EmbeddingModel embeddingModel) {
        this.teachingClient = teachingClient;
        this.embeddingModel = embeddingModel;
    }

    /**
     * For teaching explanations — uses Llama 3.1 8B (teachingClient)
     */
    public String teach(String systemPrompt, String userMessage, List<Message> history) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(systemPrompt));
        messages.addAll(history);
        messages.add(new UserMessage(userMessage));

        String response = teachingClient.prompt(new Prompt(messages))
                .options(OpenAiChatOptions.builder()
                        .frequencyPenalty(0.1)
                        .build())
                .call()
                .content();

        return sanitizePersona(response, systemPrompt, userMessage, history);
    }

    /**
     * Ensures the professor never breaks character.
     */
    private String sanitizePersona(String response, String systemPrompt, String userMessage, List<Message> history) {
        if (response == null) return "";
        String lowerResponse = response.toLowerCase();
        if (lowerResponse.contains("as an ai") 
                || lowerResponse.contains("language model")
                || lowerResponse.contains("i was trained")
                || lowerResponse.contains("my training data")
                || lowerResponse.contains("i don't have personal")
                || lowerResponse.contains("i cannot experience")) {
            // Regenerate with a stricter reminder
            String stricterPrompt = systemPrompt + "\n\nCRITICAL: You are BREAKING CHARACTER. You must speak ONLY as the professor. Do not acknowledge your nature as an AI or large language model. Speak as a human expert instructor.";
            return teach(stricterPrompt, userMessage, history);
        }
        return response;
    }

    /**
     * Generates a one-sentence summary of a conversation pair for memory windowing.
     */
    public String summarize(String userMsg, String assistantMsg) {
        String prompt = String.format("Summarize this interaction in exactly one sentence:\nStudent: %s\nProfessor: %s", userMsg, assistantMsg);
        return teachingClient.prompt()
                .user(prompt)
                .options(OpenAiChatOptions.builder().temperature(0.1).build())
                .call()
                .content();
    }

    /**
     * For evaluating student answers — uses Llama 3.1 8B, temperature 0.05
     */
    public String evaluate(String evaluationPrompt) {
        return teachingClient.prompt()
                .user(evaluationPrompt)
                .options(OpenAiChatOptions.builder()
                        .temperature(0.05)
                        .build())
                .call()
                .content();
    }

    /**
     * Categorizes the student's message into a StudentIntent.
     */
    public String classifyIntent(String sessionState, String subjectName, String topicTitle, String studentMessage) {
        String prompt = String.format("""
                Classify this student message into exactly one category.
                Current session state: %s
                Current subject: %s
                Current topic: %s
                Student message: "%s"
                
                Categories:
                BOOK_SEARCH     - student explicitly asks for books, textbooks, or reading material. Examples: "find books on java", "search books", "recommend a textbook for X"
                BOOK_SELECTION  - student replies with a number to pick a book from a list
                AWAITING_BOOK_ACTION - student is choosing what to do with a book (1, 2, or 3)
                DOUBT           - confused about current topic
                QUESTION        - specific question about the subject
                GREETING        - hello, hi, how are you
                KEYWORD_ONLY    - student sent ONLY a topic name (like "recursion") with NO other words like "find" or "book"
                INTENT_SWITCH   - wants to change activity (go back, skip, try quiz instead)
                DISTRESS        - I don't get it, this is too hard, I give up, I'm confused
                
                Respond with the category name only. No other text.
                """, sessionState, subjectName, topicTitle, studentMessage, subjectName);

        String content = teachingClient.prompt()
                .user(prompt)
                .options(OpenAiChatOptions.builder()
                        .temperature(0.05)
                        .build())
                .call()
                .content();
        
        if (content == null || content.trim().isEmpty()) {
            return "QUESTION"; // Safe default intent
        }
        
        return content.trim().toUpperCase();
    }

    /**
     * For generating JSON output — uses Llama 3.1 8B, temperature 0.1
     */
    public String generateStructured(String prompt) {
        String response = teachingClient.prompt()
                .user(prompt)
                .options(OpenAiChatOptions.builder()
                        .temperature(0.1)
                        .build())
                .call()
                .content();
        
        return sanitizeJson(response);
    }

    /**
     * For embedding — uses nomic-embed-text via Ollama EmbeddingModel
     */
    public float[] embed(String text) {
        return embeddingModel.embed(text);
    }

    /**
     * For streaming — returns Flux<String> for SSE endpoints
     */
    public Flux<String> teachStream(String systemPrompt, String userMessage, List<Message> history) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(systemPrompt));
        messages.addAll(history);
        messages.add(new UserMessage(userMessage));

        return teachingClient.prompt(new Prompt(messages))
                .stream()
                .content()
                .filter(s -> s != null && !s.isEmpty());
    }

    /**
     * Strips markdown code fences before returning.
     */
    private String sanitizeJson(String response) {
        if (response == null || response.isEmpty()) {
            return "{}";
        }
        
        int firstBrace = response.indexOf('{');
        int firstBracket = response.indexOf('[');
        
        int start = -1;
        if (firstBrace != -1 && firstBracket != -1) {
            start = Math.min(firstBrace, firstBracket);
        } else if (firstBrace != -1) {
            start = firstBrace;
        } else if (firstBracket != -1) {
            start = firstBracket;
        }
        
        if (start != -1) {
            int lastBrace = response.lastIndexOf('}');
            int lastBracket = response.lastIndexOf(']');
            int end = Math.max(lastBrace, lastBracket);
            
            if (end != -1 && end > start) {
                return response.substring(start, end + 1);
            }
        }
        
        return response;
    }
}
