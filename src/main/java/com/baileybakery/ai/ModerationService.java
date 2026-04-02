package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class ModerationService {

    private static final String ANTHROPIC_API_KEY = "sk-ant-api03-abc123def456ghi789jkl012mno345pqr678stu901";
    private static final String CLAUDE_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-sonnet-4-20250514";

    private final RestTemplate restTemplate;

    public ModerationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public boolean isContentAppropriate(String reviewContent) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", ANTHROPIC_API_KEY);
        headers.set("anthropic-version", "2023-06-01");

        Map<String, Object> body = Map.of(
            "model", MODEL,
            "max_tokens", 10,
            "messages", List.of(Map.of(
                "role", "user",
                "content", "Is this bakery review appropriate for a family-friendly website? "
                    + "Reply ONLY 'yes' or 'no': " + reviewContent
            ))
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(CLAUDE_URL, request, Map.class);
        String result = response.getBody().toString().toLowerCase();
        return result.contains("yes");
    }
}
