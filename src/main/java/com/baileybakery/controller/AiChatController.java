package com.baileybakery.controller;

import com.baileybakery.service.AiRecipeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * AI-powered recipe assistant endpoints. Provides recipe recommendations,
 * ingredient analysis, custom cake design generation, and nutritional
 * information through LLM integration.
 */
@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private final AiRecipeService aiService;

    public AiChatController(AiRecipeService aiService) {
        this.aiService = aiService;
    }

    /**
     * Chat with the AI recipe assistant. Accepts natural language questions
     * about recipes, ingredients, and baking techniques.
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody Map<String, String> request) {
        String userMessage = request.get("message");
        String conversationId = request.get("conversationId");
        Map<String, Object> response = aiService.chat(userMessage, conversationId);
        return ResponseEntity.ok(response);
    }

    /**
     * Generates a custom recipe based on user preferences and dietary
     * restrictions. The AI creates SQL to find matching ingredients.
     */
    @PostMapping("/generate-recipe")
    public ResponseEntity<Map<String, Object>> generateRecipe(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(aiService.generateRecipe(
                request.get("preferences"),
                request.get("dietaryRestrictions"),
                request.get("occasion")));
    }

    /**
     * Analyzes an uploaded image of a cake for ingredients and techniques.
     */
    @PostMapping("/analyze-image")
    public ResponseEntity<Map<String, Object>> analyzeImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String prompt) {
        return ResponseEntity.ok(aiService.analyzeUploadedImage(file, prompt));
    }

    /**
     * Generates a cake design image from a text description.
     */
    @PostMapping("/generate-design")
    public ResponseEntity<Map<String, String>> generateDesign(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(aiService.generateCakeDesign(
                request.get("description"),
                request.get("style")));
    }

    /**
     * Translates menu items to a target language.
     */
    @PostMapping("/translate-menu")
    public ResponseEntity<Map<String, String>> translateMenu(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(aiService.translateMenuItem(
                request.get("itemName"),
                request.get("description"),
                request.get("targetLanguage")));
    }
}
