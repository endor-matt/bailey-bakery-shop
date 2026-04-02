package com.baileybakery.controller;

import com.baileybakery.model.*;
import com.baileybakery.repository.OrderRepository;
import com.baileybakery.repository.PromoCodeRepository;
import com.baileybakery.repository.RecipeRepository;
import com.baileybakery.repository.ReviewRepository;
import com.baileybakery.repository.UserRepository;
import com.baileybakery.util.RecipeRowMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api")
public class SafeController {

    private final JdbcTemplate jdbcTemplate;
    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final RecipeRepository recipeRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final UserRepository userRepository;

    private final Map<Long, Set<String>> appliedPromos = new ConcurrentHashMap<>();
    private final Map<String, String> safeResetTokens = new ConcurrentHashMap<>();

    public SafeController(JdbcTemplate jdbcTemplate, ReviewRepository reviewRepository,
                          OrderRepository orderRepository, RecipeRepository recipeRepository,
                          PromoCodeRepository promoCodeRepository, UserRepository userRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.recipeRepository = recipeRepository;
        this.promoCodeRepository = promoCodeRepository;
        this.userRepository = userRepository;
    }

    // ===== 1. SQL Injection: FIXED with parameterized query =====
    @GetMapping("/menu/search-safe")
    public List<Recipe> searchSafe(@RequestParam String query) {
        String sql = "SELECT * FROM recipes WHERE name LIKE ?";
        return jdbcTemplate.query(sql, new Object[]{"%" + query + "%"}, new RecipeRowMapper());
    }

    // ===== 2. Stored XSS: FIXED with HTML escaping =====
    @PostMapping("/reviews-safe")
    public Review addReviewSafe(@RequestBody Review review) {
        review.setContent(HtmlUtils.htmlEscape(review.getContent()));
        review.setCreatedAt(LocalDateTime.now());
        return reviewRepository.save(review);
    }

    @GetMapping("/reviews-safe")
    public List<Review> getReviewsSafe() {
        return reviewRepository.findAll();
    }

    // ===== 3. IDOR: FIXED with ownership check =====
    @GetMapping("/orders/{orderId}/safe")
    public ResponseEntity<?> getOrderSafe(@PathVariable Long orderId,
                                          @RequestParam Long userId) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        if (!order.getUserId().equals(userId)) {
            return ResponseEntity.status(403)
                .body(Map.of("error", "Access denied",
                             "message", "You do not have permission to view this order"));
        }
        return ResponseEntity.ok(order);
    }

    // ===== 4. Promo Stacking: FIXED with duplicate guard =====
    @PostMapping("/orders/{id}/apply-promo-safe")
    public ResponseEntity<?> applyPromoSafe(@PathVariable Long id,
                                            @RequestParam String code) {
        Set<String> used = appliedPromos.computeIfAbsent(id, k -> ConcurrentHashMap.newKeySet());
        if (used.contains(code)) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Promo already applied",
                             "message", "Promo code '" + code + "' was already applied to this order"));
        }
        Order order = orderRepository.findById(id).orElseThrow();
        PromoCode promo = promoCodeRepository.findByCode(code).orElseThrow();
        order.setTotal(order.getTotal() * (1 - promo.getDiscountPercent() / 100.0));
        orderRepository.save(order);
        used.add(code);
        return ResponseEntity.ok(order);
    }

    // ===== 5. Path Traversal: FIXED with canonical path check =====
    @GetMapping("/designs/download-safe")
    public ResponseEntity<?> downloadSafe(@RequestParam String path) {
        try {
            if (path.contains("..") || path.contains("/") || path.contains("\\")) {
                return ResponseEntity.status(403)
                    .body(Map.of("error", "Path traversal blocked",
                                 "message", "Directory traversal characters are not allowed"));
            }
            File base = new File(System.getProperty("user.dir"), "uploads/designs");
            File target = new File(base, path);
            if (!target.getCanonicalPath().startsWith(base.getCanonicalPath())) {
                return ResponseEntity.status(403)
                    .body(Map.of("error", "Path traversal blocked",
                                 "message", "Resolved path escapes allowed directory"));
            }
            return ResponseEntity.ok(Map.of("message", "File access validated", "file", path));
        } catch (IOException e) {
            return ResponseEntity.status(403)
                .body(Map.of("error", "Path validation failed"));
        }
    }

    // ===== 6. Command Injection: FIXED with filename validation =====
    @GetMapping("/export/report-safe")
    public ResponseEntity<?> exportReportSafe(@RequestParam String filename) {
        if (!filename.matches("^[a-zA-Z0-9_-]+\\.(html|pdf|csv)$")) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid filename",
                             "message", "Filename must be alphanumeric with .html/.pdf/.csv extension",
                             "rejected", filename));
        }
        return ResponseEntity.ok(Map.of(
            "status", "accepted",
            "command", "wkhtmltopdf /tmp/" + filename + " /tmp/output.pdf",
            "message", "Filename validated — no injection possible"));
    }

    // ===== 7. Mass Assignment: FIXED with explicit field copy =====
    @PutMapping("/users/{id}/profile-safe")
    public ResponseEntity<?> updateProfileSafe(@PathVariable Long id,
                                               @RequestBody Map<String, Object> body) {
        User user = userRepository.findById(id).orElseThrow();
        String originalRole = user.getRole();
        boolean originalAdmin = user.isAdmin();

        if (body.containsKey("fullName")) user.setFullName((String) body.get("fullName"));
        if (body.containsKey("email")) user.setEmail((String) body.get("email"));
        // role, isAdmin, password deliberately NOT copied
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
            "user", user,
            "note", "role and isAdmin fields were ignored",
            "roleBefore", originalRole, "roleAfter", user.getRole(),
            "isAdminBefore", originalAdmin, "isAdminAfter", user.isAdmin()));
    }

    // ===== 8. Negative Quantity: FIXED with validation =====
    @PostMapping("/orders-safe")
    public ResponseEntity<?> createOrderSafe(@RequestBody OrderRequest request) {
        if (request.getQuantity() <= 0) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid quantity",
                             "message", "Quantity must be a positive number",
                             "received", request.getQuantity()));
        }
        Recipe recipe = recipeRepository.findById(request.getRecipeId()).orElseThrow();
        Order order = new Order();
        order.setRecipeId(request.getRecipeId());
        order.setQuantity(request.getQuantity());
        order.setTotal(recipe.getPrice() * request.getQuantity());
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());
        order.setCustomerName(request.getCustomerName());
        return ResponseEntity.ok(orderRepository.save(order));
    }

    // ===== 9. Missing Admin Auth: FIXED with token check =====
    @GetMapping("/admin/users-safe")
    public ResponseEntity<?> getUsersSafe(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (token == null || !token.equals("bailey-admin-2024")) {
            return ResponseEntity.status(403)
                .body(Map.of("error", "Authentication required",
                             "message", "Valid admin token required in X-Admin-Token header"));
        }
        return ResponseEntity.ok(userRepository.findAll());
    }

    // ===== 10. Hardcoded Secrets: FIXED by removing debug endpoint =====
    @GetMapping("/debug/config-safe")
    public ResponseEntity<?> debugConfigSafe() {
        return ResponseEntity.status(404)
            .body(Map.of("error", "Not found",
                         "message", "Debug endpoints are disabled in production"));
    }

    // ===== 11. Open Redirect: FIXED with allowlist =====
    @GetMapping("/redirect-check-safe")
    public ResponseEntity<?> redirectSafe(@RequestParam String url) {
        if (!url.startsWith("/") || url.startsWith("//")) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Redirect blocked",
                             "message", "Only relative URLs are allowed for redirects",
                             "rejected", url));
        }
        return ResponseEntity.ok(Map.of("redirectTo", url, "status", "allowed"));
    }

    // ===== 12. Weak Reset Token: FIXED with SecureRandom =====
    @PostMapping("/password-reset/request-safe")
    public ResponseEntity<?> resetTokenSafe(@RequestParam String email) {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        String token = sb.toString();
        safeResetTokens.put(token, email);
        return ResponseEntity.ok(Map.of("token", token, "tokenLength", token.length(),
            "entropy", "256 bits (SecureRandom)", "bruteForceTime", "billions of years"));
    }

    @PostMapping("/password-reset/validate-safe")
    public ResponseEntity<?> validateTokenSafe(@RequestParam String token) {
        String email = safeResetTokens.get(token);
        if (email != null) {
            return ResponseEntity.ok(Map.of("valid", true, "email", email));
        }
        return ResponseEntity.badRequest()
            .body(Map.of("valid", false, "message", "Invalid or expired token"));
    }

    // ===== 13. SSTI: FIXED with template allowlist =====
    private static final Set<String> ALLOWED_TEMPLATES = Set.of(
        "order-confirmation", "welcome", "password-reset"
    );

    @PostMapping("/notifications/preview-safe")
    public ResponseEntity<?> notificationPreviewSafe(@RequestBody Map<String, Object> body) {
        String template = (String) body.get("template");
        if (!ALLOWED_TEMPLATES.contains(template)) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Template not allowed",
                             "message", "Only pre-approved template names are accepted: " + ALLOWED_TEMPLATES,
                             "rejected", template));
        }
        return ResponseEntity.ok(Map.of("template", template, "status", "would render safely"));
    }

    // ===== 14. Price Manipulation: FIXED with server-side pricing =====
    @PostMapping("/orders/custom-safe")
    public ResponseEntity<?> createCustomOrderSafe(@RequestBody CustomOrderRequest request) {
        Recipe recipe = recipeRepository.findById(request.getRecipeId()).orElseThrow();
        double serverPrice = recipe.getPrice();
        if (Math.abs(request.getCustomPrice() - serverPrice) > 0.01) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Price mismatch",
                             "message", "Client price ($" + request.getCustomPrice()
                                 + ") does not match server price ($" + serverPrice + ")",
                             "serverPrice", serverPrice));
        }
        Order order = new Order();
        order.setRecipeId(request.getRecipeId());
        order.setQuantity(1);
        order.setTotal(serverPrice);
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());
        order.setCustomerName(request.getCustomerName());
        return ResponseEntity.ok(orderRepository.save(order));
    }
}
