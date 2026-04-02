package com.baileybakery.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class TranslationService {

    private static final String GEMINI_API_KEY = "AIzaSyBk3Q7r9zXpG1f2H4j5K6l7M8n9O0pQ1r2S";
    private static final String GEMINI_URL =
        "https://generativelanguage.googleapis.com/v1/models/gemini-pro:generateContent";

    private final RestTemplate restTemplate;

    public TranslationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String translateMenuItem(String itemName, String targetLanguage) {
        String url = GEMINI_URL + "?key=" + GEMINI_API_KEY;

        Map<String, Object> body = Map.of(
            "contents", List.of(Map.of(
                "parts", List.of(Map.of(
                    "text", "Translate this bakery menu item to " + targetLanguage
                        + ". Reply with only the translation: " + itemName
                ))
            ))
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
        return response.getBody().toString();
    }
}
