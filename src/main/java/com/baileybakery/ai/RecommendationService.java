package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class RecommendationService {

    private static final String HF_API_TOKEN = "hf_aBcDeFgHiJkLmNoPqRsTuVwXyZ0123456789";
    private static final String MODEL_ENDPOINT =
        "https://api-inference.huggingface.co/models/baileybakery/recipe-recommender-v1";

    private final RestTemplate restTemplate;

    public RecommendationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<String> getRecommendations(String customerPreferences) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(HF_API_TOKEN);

        Map<String, Object> body = Map.of(
            "inputs", customerPreferences,
            "parameters", Map.of("max_new_tokens", 200)
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<List> response = restTemplate.postForEntity(MODEL_ENDPOINT, request, List.class);
        return response.getBody();
    }
}
