package com.baileybakery.controller;

import com.baileybakery.model.Recipe;
import com.baileybakery.repository.RecipeRepository;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeRepository recipeRepository;

    public RecipeController(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    @GetMapping
    public List<Recipe> getAllRecipes() {
        return recipeRepository.findAll();
    }

    @GetMapping("/{id}")
    public Recipe getRecipe(@PathVariable Long id, Authentication auth) {
        return recipeRepository.findById(id).orElseThrow();
    }

    @PostMapping
    public Recipe createRecipe(@RequestBody Recipe recipe) {
        return recipeRepository.save(recipe);
    }

    @PutMapping("/{id}")
    public Recipe updateRecipe(@PathVariable Long id, @RequestBody Recipe updated) {
        Recipe existing = recipeRepository.findById(id).orElseThrow();
        existing.setName(updated.getName());
        existing.setIngredients(updated.getIngredients());
        existing.setInstructions(updated.getInstructions());
        return recipeRepository.save(existing);
    }

    @PutMapping("/{id}/price")
    public Recipe updatePrice(@PathVariable Long id, @RequestBody Map<String, Double> body) {
        Recipe recipe = recipeRepository.findById(id).orElseThrow();
        recipe.setPrice(body.get("price"));
        return recipeRepository.save(recipe);
    }

    @DeleteMapping("/{id}")
    public void deleteRecipe(@PathVariable Long id) {
        recipeRepository.deleteById(id);
    }

    @GetMapping("/{id}/safe-view")
    public ResponseEntity<String> safeView(@PathVariable Long id) {
        Recipe recipe = recipeRepository.findById(id).orElseThrow();
        String safeName = StringEscapeUtils.escapeHtml4(recipe.getName());
        return ResponseEntity.ok("<h1>" + safeName + "</h1>");
    }
}
