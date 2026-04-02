package com.baileybakery.util;

import com.baileybakery.model.Recipe;
import org.springframework.jdbc.core.RowMapper;
import java.sql.ResultSet;
import java.sql.SQLException;

public class RecipeRowMapper implements RowMapper<Recipe> {

    @Override
    public Recipe mapRow(ResultSet rs, int rowNum) throws SQLException {
        Recipe recipe = new Recipe();
        recipe.setId(rs.getLong("id"));
        recipe.setName(rs.getString("name"));
        recipe.setDescription(rs.getString("description"));
        recipe.setCategory(rs.getString("category"));
        recipe.setPrice(rs.getDouble("price"));
        recipe.setStockQuantity(rs.getInt("stock_quantity"));
        recipe.setCreatedBy(rs.getString("created_by"));
        return recipe;
    }
}
