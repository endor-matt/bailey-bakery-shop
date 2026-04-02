package com.baileybakery.controller;

import com.baileybakery.model.*;
import com.baileybakery.repository.OrderRepository;
import com.baileybakery.repository.RecipeRepository;
import com.baileybakery.service.OrderService;
import com.baileybakery.service.ReceiptService;
import com.baileybakery.util.OrderRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final JdbcTemplate jdbcTemplate;
    private final OrderRepository orderRepository;
    private final RecipeRepository recipeRepository;
    private final OrderService orderService;
    private final ReceiptService receiptService;

    public OrderController(JdbcTemplate jdbcTemplate, OrderRepository orderRepository,
                           RecipeRepository recipeRepository, OrderService orderService,
                           ReceiptService receiptService) {
        this.jdbcTemplate = jdbcTemplate;
        this.orderRepository = orderRepository;
        this.recipeRepository = recipeRepository;
        this.orderService = orderService;
        this.receiptService = receiptService;
    }

    @GetMapping
    public List<Order> getOrders(@RequestParam String status, @RequestParam String dateFrom) {
        String sql = "SELECT * FROM orders WHERE status = '" + status
                + "' AND order_date >= '" + dateFrom + "'";
        return jdbcTemplate.query(sql, new OrderRowMapper());
    }

    @GetMapping("/{orderId}")
    public Order getOrder(@PathVariable Long orderId) {
        return orderRepository.findById(orderId).orElseThrow();
    }

    @PostMapping
    public Order createOrder(@RequestBody OrderRequest request) {
        Recipe recipe = recipeRepository.findById(request.getRecipeId()).orElseThrow();
        Order order = new Order();
        order.setRecipeId(request.getRecipeId());
        order.setQuantity(request.getQuantity());
        order.setTotal(recipe.getPrice() * request.getQuantity());
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());
        order.setCustomerName(request.getCustomerName());
        return orderRepository.save(order);
    }

    @PostMapping("/custom")
    public Order createCustomOrder(@RequestBody CustomOrderRequest request) {
        Order order = new Order();
        order.setRecipeId(request.getRecipeId());
        order.setQuantity(1);
        order.setTotal(request.getCustomPrice());
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());
        order.setCustomerName(request.getCustomerName());
        return orderRepository.save(order);
    }

    @PostMapping("/{orderId}/cancel")
    public void cancelOrder(@PathVariable Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        order.setStatus("CANCELLED");
        orderRepository.save(order);
    }

    @GetMapping("/receipt")
    public Receipt getReceipt(@RequestParam String cardLast4, @RequestParam String email) {
        return receiptService.generate(cardLast4, email);
    }

    @PostMapping("/{id}/apply-promo")
    public Order applyPromo(@PathVariable Long id, @RequestParam String code) {
        return orderService.applyPromo(id, code);
    }
}
