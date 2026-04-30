package com.professor.agent.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
@ConditionalOnProperty(name = "spring.ai.openai.chat.enabled", havingValue = "true")
public class TestController {

    private final ChatClient chatClient;

    @Autowired
    public TestController(OpenAiChatModel openAiChatModel) {
        if (openAiChatModel != null) {
            this.chatClient = ChatClient.builder(openAiChatModel).build();
        } else {
            this.chatClient = null;
        }
    }

    @PostMapping("/llm")
    public Map<String, String> testLlm(@RequestBody Map<String, String> body) {
        String response = chatClient.prompt()
                .user(body.getOrDefault("message", "Say hello in one sentence."))
                .call()
                .content();
        return Map.of("response", response);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "professor-agent");
    }
}