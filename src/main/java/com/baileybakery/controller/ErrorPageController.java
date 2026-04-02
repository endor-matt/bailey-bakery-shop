package com.baileybakery.controller;

import com.baileybakery.repository.RecipeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ErrorPageController {

    private final RecipeRepository recipeRepository;

    public ErrorPageController(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    @GetMapping("/error-page")
    public String error(@RequestParam String message, Model model) {
        model.addAttribute("errorMessage", message);
        return "error-page";
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("recipes", recipeRepository.findAll());
        return "admin/dashboard";
    }
}
