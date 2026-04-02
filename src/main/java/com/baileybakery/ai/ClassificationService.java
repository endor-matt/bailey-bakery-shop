package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class ClassificationService {

    private static final String OPENAI_API_KEY =
        "sk-proj-abc123def456ghi789jkl012mno345pqr678stu901vwx234yz";
    private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-3.5-turbo";

    private final RestTemplate restTemplate;

    public ClassificationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String classifyReviewSentiment(String reviewContent) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(OPENAI_API_KEY);

        String prompt = "Classify the sentiment of this bakery review as "
            + "POSITIVE, NEUTRAL, or NEGATIVE. Reply with one word only: " + reviewContent;

        Map<String, Object> body = Map.of(
            "model", MODEL,
            "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(OPENAI_URL, request, Map.class);

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        return ((String) message.get("content")).trim();
    }
}
