package com.baileybakery.ai;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private static final String OPENAI_API_KEY =
        "sk-proj-abc123def456ghi789jkl012mno345pqr678stu901vwx234yz";
    private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-4";

    private final RestTemplate restTemplate;
    private final JdbcTemplate jdbcTemplate;

    public ChatService(RestTemplate restTemplate, JdbcTemplate jdbcTemplate) {
        this.restTemplate = restTemplate;
        this.jdbcTemplate = jdbcTemplate;
    }

    public String chat(String userMessage) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(OPENAI_API_KEY);

        Map<String, Object> body = Map.of(
            "model", MODEL,
            "messages", List.of(Map.of("role", "user", "content", userMessage))
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(OPENAI_URL, request, Map.class);

        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        return (String) message.get("content");
    }

    public List<Map<String, Object>> aiSearch(String userQuestion) {
        String prompt = "Convert this question to a SQL query against a 'recipes' table "
            + "with columns (id, name, description, category, price, stock_quantity). "
            + "Return ONLY the SQL, no explanation: " + userQuestion;

        String sql = chat(prompt);
        return jdbcTemplate.queryForList(sql);
    }
}
