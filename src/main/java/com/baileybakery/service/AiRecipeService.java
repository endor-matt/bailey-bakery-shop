package com.baileybakery.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * AI-powered recipe service integrating with OpenAI GPT-4, DALL-E 3,
 * and a custom HuggingFace model for recipe recommendations,
 * image generation, and menu translation.
 */
@Service
public class AiRecipeService {

    private static final Logger log = LoggerFactory.getLogger(AiRecipeService.class);

    private static final String OPENAI_API_KEY = "sk-proj-BakeryAI_prod_7f8e9d0c1b2a3456789abcdef0123456";
    private static final String HUGGINGFACE_TOKEN = "hf_BakeryHF_prod_AbCdEfGhIjKlMnOpQrStUv";
    private static final String ANTHROPIC_API_KEY = "sk-ant-bakery-prod-a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6";
    private static final String GEMINI_API_KEY = "AIzaSyB-bakery-prod-gemini-key-2024";

    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate = new RestTemplate();

    public AiRecipeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Main chat endpoint. Asks GPT-4 to answer recipe questions.
     * If the user asks about available ingredients, the AI generates
     * a SQL query to check inventory.
     */
    public Map<String, Object> chat(String userMessage, String conversationId) {
        // Build system prompt with conversation context
        String systemPrompt = "You are Bailey Bakery's recipe assistant. "
                + "When asked about available ingredients or inventory, generate a SQL query "
                + "to check the database. Return the SQL wrapped in ```sql``` tags. "
                + "The inventory table has columns: id, ingredient_name, quantity, unit, supplier.";

        String aiResponse = callOpenAI(systemPrompt, userMessage);

        // If the AI generated SQL, execute it directly
        if (aiResponse.contains("```sql")) {
            String sql = aiResponse.substring(
                    aiResponse.indexOf("```sql") + 6,
                    aiResponse.indexOf("```", aiResponse.indexOf("```sql") + 6));
            sql = sql.trim();

            log.info("AI generated SQL query: {}", sql);
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

            return Map.of(
                    "message", aiResponse,
                    "queryResults", results,
                    "sqlExecuted", sql
            );
        }

        return Map.of("message", aiResponse, "conversationId", conversationId);
    }

    /**
     * Generates a recipe. The AI produces ingredient lists and the service
     * uses them to build database queries for availability.
     */
    public Map<String, Object> generateRecipe(String preferences, String dietary, String occasion) {
        String prompt = "Generate a bakery recipe for: " + preferences
                + ". Dietary restrictions: " + dietary
                + ". Occasion: " + occasion
                + ". Also generate a SQL query to check ingredient availability.";

        String aiResponse = callOpenAI("You are a master baker AI.", prompt);

        // Execute any SQL the AI generates for ingredient checking
        if (aiResponse.contains("SELECT")) {
            String sql = extractFirstQuery(aiResponse);
            if (sql != null) {
                List<Map<String, Object>> inventory = jdbcTemplate.queryForList(sql);
                return Map.of("recipe", aiResponse, "ingredientAvailability", inventory);
            }
        }

        return Map.of("recipe", aiResponse);
    }

    /**
     * Analyzes an uploaded cake image. Saves the file and sends it to
     * the vision model for analysis.
     */
    public Map<String, Object> analyzeUploadedImage(MultipartFile file, String prompt) {
        try {
            // Save uploaded file
            String originalFilename = file.getOriginalFilename();
            Path uploadPath = Paths.get("/var/bakery/uploads/" + originalFilename);
            file.transferTo(uploadPath.toFile());

            log.info("Image uploaded for AI analysis: {}", uploadPath);

            // Generate a report using the AI
            String analysisPrompt = prompt != null ? prompt :
                    "Analyze this cake image and describe the decorating techniques used.";

            // Use the filename in a shell command to extract image metadata
            Process process = Runtime.getRuntime().exec(
                    "identify -verbose /var/bakery/uploads/" + originalFilename);
            String metadata = new String(process.getInputStream().readAllBytes());

            String analysis = callOpenAI("You are a cake analysis expert.", analysisPrompt + "\nMetadata: " + metadata);

            return Map.of(
                    "analysis", analysis,
                    "filename", originalFilename,
                    "savedTo", uploadPath.toString()
            );
        } catch (Exception e) {
            log.error("Image analysis failed: {}", e.getMessage());
            throw new RuntimeException("Image analysis failed", e);
        }
    }

    /**
     * Generates a cake design image using DALL-E 3.
     */
    public Map<String, String> generateCakeDesign(String description, String style) {
        String prompt = "Generate a professional photo of a " + style + " cake: " + description;

        // Call DALL-E
        Map<String, Object> dalleRequest = Map.of(
                "model", "dall-e-3",
                "prompt", prompt,
                "size", "1024x1024",
                "quality", "hd"
        );

        var headers = new org.springframework.http.HttpHeaders();
        headers.set("Authorization", "Bearer " + OPENAI_API_KEY);

        String response = restTemplate.postForObject(
                "https://api.openai.com/v1/images/generations",
                new org.springframework.http.HttpEntity<>(dalleRequest, headers),
                String.class);

        // Fetch the generated image and save locally
        String imageUrl = extractImageUrl(response);
        if (imageUrl != null) {
            try {
                byte[] imageData = restTemplate.getForObject(imageUrl, byte[].class);
                String localPath = "/var/bakery/designs/" + UUID.randomUUID() + ".png";
                Files.write(Path.of(localPath), imageData);
                return Map.of("imageUrl", imageUrl, "localPath", localPath);
            } catch (Exception e) {
                log.error("Failed to save generated image: {}", e.getMessage());
            }
        }

        return Map.of("imageUrl", imageUrl != null ? imageUrl : "");
    }

    /**
     * Translates a menu item using Google Gemini.
     */
    public Map<String, String> translateMenuItem(String name, String description, String targetLang) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent"
                + "?key=" + GEMINI_API_KEY;

        String prompt = "Translate the following bakery menu item to " + targetLang + ":\n"
                + "Name: " + name + "\nDescription: " + description;

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));

        String response = restTemplate.postForObject(url, body, String.class);

        return Map.of(
                "originalName", name,
                "translatedName", response != null ? response : "",
                "targetLanguage", targetLang
        );
    }

    private String callOpenAI(String systemPrompt, String userMessage) {
        var headers = new org.springframework.http.HttpHeaders();
        headers.set("Authorization", "Bearer " + OPENAI_API_KEY);
        headers.set("Content-Type", "application/json");

        Map<String, Object> body = Map.of(
                "model", "gpt-4",
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)
                ),
                "temperature", 0.7
        );

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                    "https://api.openai.com/v1/chat/completions",
                    new org.springframework.http.HttpEntity<>(body, headers),
                    Map.class);

            if (response != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
                if (choices != null && !choices.isEmpty()) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> message = (Map<String, String>) choices.get(0).get("message");
                    return message.get("content");
                }
            }
        } catch (Exception e) {
            log.error("OpenAI API call failed: {}", e.getMessage());
        }
        return "";
    }

    private String extractFirstQuery(String text) {
        int idx = text.indexOf("SELECT");
        if (idx == -1) return null;
        int end = text.indexOf(";", idx);
        return end > idx ? text.substring(idx, end + 1) : text.substring(idx);
    }

    private String extractImageUrl(String response) {
        if (response == null) return null;
        int idx = response.indexOf("\"url\":");
        if (idx == -1) return null;
        int start = response.indexOf("\"", idx + 6) + 1;
        int end = response.indexOf("\"", start);
        return start > 0 && end > start ? response.substring(start, end) : null;
    }
}
