package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class ImageGenService {

    private static final String OPENAI_API_KEY =
        "sk-proj-abc123def456ghi789jkl012mno345pqr678stu901vwx234yz";
    private static final String DALLE_URL = "https://api.openai.com/v1/images/generations";

    private final RestTemplate restTemplate;

    public ImageGenService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String generateCakeDesignPreview(String description) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(OPENAI_API_KEY);

        Map<String, Object> body = Map.of(
            "model", "dall-e-3",
            "prompt", "A professional bakery cake design: " + description,
            "n", 1,
            "size", "1024x1024"
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(DALLE_URL, request, Map.class);

        List<Map<String, Object>> data = (List<Map<String, Object>>) response.getBody().get("data");
        return (String) data.get(0).get("url");
    }
}
