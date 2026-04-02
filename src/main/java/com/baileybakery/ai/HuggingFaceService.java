package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class HuggingFaceService {

    private static final String HF_API_TOKEN = "hf_aBcDeFgHiJkLmNoPqRsTuVwXyZ0123456789";
    private static final String EMBEDDING_MODEL =
        "https://api-inference.huggingface.co/models/sentence-transformers/all-MiniLM-L6-v2";

    private final RestTemplate restTemplate;

    public HuggingFaceService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public List<Float> getRecipeEmbedding(String recipeDescription) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(HF_API_TOKEN);

        Map<String, Object> body = Map.of(
            "inputs", recipeDescription
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<List> response = restTemplate.postForEntity(EMBEDDING_MODEL, request, List.class);
        return response.getBody();
    }

    public List<Float> getSimilarRecipes(String description, int topK) {
        List<Float> queryEmbedding = getRecipeEmbedding(description);
        return queryEmbedding;
    }
}
