package com.baileybakery.controller;

import com.baileybakery.model.Recipe;
import com.baileybakery.util.RecipeRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final JdbcTemplate jdbcTemplate;

    public MenuController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/search")
    public List<Recipe> search(@RequestParam String query) {
        String sql = "SELECT * FROM recipes WHERE name LIKE '%" + query + "%'";
        return jdbcTemplate.query(sql, new RecipeRowMapper());
    }

    @GetMapping("/category")
    public List<Recipe> findByCategory(@RequestParam String category) {
        String sql = "SELECT * FROM recipes WHERE category = ?";
        return jdbcTemplate.query(sql, new Object[]{category}, new RecipeRowMapper());
    }
}
