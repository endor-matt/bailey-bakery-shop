package com.baileybakery.service;

import com.baileybakery.exception.OutOfStockException;
import com.baileybakery.model.Order;
import com.baileybakery.model.PromoCode;
import com.baileybakery.model.Recipe;
import com.baileybakery.repository.OrderRepository;
import com.baileybakery.repository.PromoCodeRepository;
import com.baileybakery.repository.RecipeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final RecipeRepository recipeRepository;
    private final PromoCodeRepository promoCodeRepository;

    public OrderService(OrderRepository orderRepository, RecipeRepository recipeRepository,
                        PromoCodeRepository promoCodeRepository) {
        this.orderRepository = orderRepository;
        this.recipeRepository = recipeRepository;
        this.promoCodeRepository = promoCodeRepository;
    }

    public Order placeOrder(Long recipeId, int quantity, String customerName) {
        Recipe recipe = recipeRepository.findById(recipeId).orElseThrow();
        if (recipe.getStockQuantity() >= quantity) {
            recipe.setStockQuantity(recipe.getStockQuantity() - quantity);
            recipeRepository.save(recipe);

            Order order = new Order();
            order.setRecipeId(recipeId);
            order.setQuantity(quantity);
            order.setTotal(recipe.getPrice() * quantity);
            order.setStatus("CONFIRMED");
            order.setOrderDate(LocalDateTime.now());
            order.setCustomerName(customerName);
            return orderRepository.save(order);
        }
        throw new OutOfStockException("Not enough inventory");
    }

    public void logOrderEvent(String customerName, double total) {
        logger.info("New order placed by: " + customerName + " for $" + total);
    }

    public Order applyPromo(Long orderId, String code) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        PromoCode promo = promoCodeRepository.findByCode(code).orElseThrow();
        order.setTotal(order.getTotal() * (1 - promo.getDiscountPercent() / 100.0));
        return orderRepository.save(order);
    }

    public void safeLogOrder(String username, Long recipeId, double total) {
        logger.info("Order placed by user {} for recipe {} with total {}", username, recipeId, total);
    }
}
