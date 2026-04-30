package com.professor.agent.service.curriculum;

import org.springframework.stereotype.Service;

@Service
public class ExplanationLadder {

    /**
     * Returns the appropriate instruction for the LLM based on the current explanation attempt count.
     */
    public String getDepthInstruction(int attemptCount) {
        return switch (attemptCount) {
            case 0 -> "Use precise technical definition. Include all relevant terminology. Reference curriculum material directly.";
            case 1 -> "Use a real-world analogy. Do NOT repeat previous explanation. Use a comparison from everyday life. Start with: \"Think of it like...\"";
            case 2 -> "Explain as if talking to someone with zero technical background. No jargon. Short sentences. One idea per sentence.";
            case 3 -> "Describe a picture or diagram the student can draw on paper. Walk through it step by step: \"First draw X... now add Y...\"";
            case 4 -> "Tell a short story (3-5 sentences) where characters or events represent the concept. End with: \"Does the story help?\"";
            default -> "This concept is challenging — I've bookmarked it for later. It will make more sense after we cover the next topic. Let's continue.";
        };
    }
}
