package com.baileybakery.service;

import com.baileybakery.model.Recipe;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RecipeSearchService {

    @PersistenceContext
    private EntityManager entityManager;

    @SuppressWarnings("unchecked")
    public List<Recipe> searchByCategory(String category) {
        String hql = "FROM Recipe WHERE category = '" + category + "'";
        return entityManager.createQuery(hql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Recipe> searchByName(String name) {
        String hql = "FROM Recipe WHERE name LIKE '%" + name + "%'";
        return entityManager.createQuery(hql).getResultList();
    }

    @SuppressWarnings("unchecked")
    public List<Recipe> searchByPriceRange(String minPrice, String maxPrice) {
        String hql = "FROM Recipe WHERE price BETWEEN " + minPrice + " AND " + maxPrice;
        return entityManager.createQuery(hql).getResultList();
    }
}
