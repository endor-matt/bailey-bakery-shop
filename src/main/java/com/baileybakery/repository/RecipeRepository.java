package com.baileybakery.repository;

import com.baileybakery.model.Recipe;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    List<Recipe> findByCategory(String category);

    List<Recipe> findByCreatedBy(String username);
}
