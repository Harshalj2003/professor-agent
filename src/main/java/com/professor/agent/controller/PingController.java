package com.professor.agent.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/public")
public class PingController {

    @Autowired
    private ChatClient teachingClient;

    @Value("${spring.ai.ollama.base-url}")
    private String llmUrl;

    @Value("${spring.ai.ollama.chat.options.model}")
    private String modelName;

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("status", "alive", "version", "2.6-timeout-fix");
    }

    @GetMapping("/test-llm")
    public Map<String, Object> testLlm() {
        Map<String, Object> report = new HashMap<>();
        report.put("checking_url", llmUrl);
        report.put("using_model", modelName);
        try {
            String response = teachingClient.prompt("Hi")
                    .call()
                    .content();
            report.put("success", true);
            report.put("llm_response", response);
        } catch (Exception e) {
            report.put("success", false);
            report.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return report;
    }
}
