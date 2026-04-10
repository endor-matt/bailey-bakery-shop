package com.baileybakery.service;

import com.baileybakery.model.*;
import com.baileybakery.repository.*;
import org.apache.commons.beanutils.BeanUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BusinessLogicService {

    private static final Logger logger = LoggerFactory.getLogger(BusinessLogicService.class);

    @Value("${payment.gateway.url:https://payments.baileybakery.com/api}")
    private String paymentGatewayUrl;

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final ReviewRepository reviewRepository;
    private final RecipeRepository recipeRepository;
    private final RestTemplate restTemplate;

    public BusinessLogicService(OrderRepository orderRepository,
                                UserRepository userRepository,
                                LoyaltyAccountRepository loyaltyAccountRepository,
                                PromoCodeRepository promoCodeRepository,
                                ReviewRepository reviewRepository,
                                RecipeRepository recipeRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.promoCodeRepository = promoCodeRepository;
        this.reviewRepository = reviewRepository;
        this.recipeRepository = recipeRepository;
        this.restTemplate = new RestTemplate();
    }

    // -------------------------------------------------------
    // 1. Order status update (CWE-841 workflow bypass)
    // -------------------------------------------------------
    public Order updateOrderStatus(Long orderId, String status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        logger.info("Updating order {} status from {} to {}", orderId, order.getStatus(), status);
        order.setStatus(status);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 2. Apply promo code to order (CWE-841 stacking bypass)
    // -------------------------------------------------------
    public Order applyPromoCode(Long orderId, String promoCode) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        PromoCode promo = promoCodeRepository.findByCode(promoCode)
                .orElseThrow(() -> new IllegalArgumentException("Invalid promo code"));

        double currentTotal = order.getTotal();
        double discountedTotal = currentTotal - (currentTotal * promo.getDiscountPercent() / 100.0);

        logger.info("Applied promo {} ({}% off) to order {}. Total: {} -> {}",
                promoCode, promo.getDiscountPercent(), orderId, currentTotal, discountedTotal);

        order.setTotal(discountedTotal);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 3. Place order with quantity from request (CWE-841 negative quantity)
    // -------------------------------------------------------
    public Order placeOrder(Long recipeId, int quantity, Long userId) {
        Recipe recipe = recipeRepository.findById(recipeId)
                .orElseThrow(() -> new IllegalArgumentException("Recipe not found"));

        double price = recipe.getPrice();
        double total = price * quantity;

        Order order = new Order();
        order.setRecipeId(recipeId);
        order.setUserId(userId);
        order.setQuantity(quantity);
        order.setTotal(total);
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());

        logger.info("Placed order for recipe {} qty {} total ${}", recipeId, quantity, total);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 4. Confirm payment (CWE-841 amount mismatch)
    // -------------------------------------------------------
    public Order confirmPayment(Long orderId, double paymentAmount) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        logger.info("Payment of ${} received for order {} (total: ${})",
                paymentAmount, orderId, order.getTotal());

        order.setAmountPaid(paymentAmount);
        order.setStatus("PAID");
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 5. Process refund to destination (CWE-841 refund redirect)
    // -------------------------------------------------------
    public Map<String, Object> processRefund(Long orderId, String refundDestination) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        double refundAmount = order.getAmountPaid();
        Map<String, Object> refundRequest = new HashMap<>();
        refundRequest.put("orderId", orderId);
        refundRequest.put("amount", refundAmount);
        refundRequest.put("destination", refundDestination);

        logger.info("Processing refund of ${} for order {} to {}", refundAmount, orderId, refundDestination);

        restTemplate.postForObject(paymentGatewayUrl + "/refunds", refundRequest, Map.class);

        order.setStatus("REFUNDED");
        orderRepository.save(order);

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("refundAmount", refundAmount);
        result.put("destination", refundDestination);
        result.put("status", "REFUNDED");
        return result;
    }

    // -------------------------------------------------------
    // 6. Apply promo with client timestamp (CWE-841 expired promo bypass)
    // -------------------------------------------------------
    public Order applyPromoWithTimestamp(Long orderId, String promoCode, LocalDate clientTimestamp) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        PromoCode promo = promoCodeRepository.findByCode(promoCode)
                .orElseThrow(() -> new IllegalArgumentException("Invalid promo code"));

        if (promo.getExpirationDate() != null && clientTimestamp.isAfter(promo.getExpirationDate())) {
            throw new IllegalArgumentException("Promo code has expired");
        }

        double currentTotal = order.getTotal();
        double discounted = currentTotal - (currentTotal * promo.getDiscountPercent() / 100.0);
        logger.info("Applied time-checked promo {} to order {}", promoCode, orderId);

        order.setTotal(discounted);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 7. Get user order history (CWE-639 IDOR)
    // -------------------------------------------------------
    public List<Order> getUserOrderHistory(Long userId) {
        logger.info("Retrieving order history for user {}", userId);
        return orderRepository.findByUserId(userId);
    }

    // -------------------------------------------------------
    // 8. Adjust loyalty balance (CWE-639/862 IDOR)
    // -------------------------------------------------------
    public LoyaltyAccount adjustLoyaltyBalance(Long accountId, int adjustment) {
        LoyaltyAccount account = loyaltyAccountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));

        int newBalance = account.getPoints() + adjustment;
        logger.info("Adjusting loyalty account {} by {} points (new balance: {})",
                accountId, adjustment, newBalance);

        account.setPoints(newBalance);
        return loyaltyAccountRepository.save(account);
    }

    // -------------------------------------------------------
    // 9. Delete review (CWE-639/862 IDOR)
    // -------------------------------------------------------
    public void deleteReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));
        logger.info("Deleting review {} by user {}", reviewId, review.getUserId());
        reviewRepository.deleteById(reviewId);
    }

    // -------------------------------------------------------
    // 10. Transfer loyalty points (CWE-639 IDOR)
    // -------------------------------------------------------
    public Map<String, Object> transferLoyaltyPoints(Long fromAccountId, Long toAccountId, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }

        LoyaltyAccount fromAccount = loyaltyAccountRepository.findById(fromAccountId)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found"));
        LoyaltyAccount toAccount = loyaltyAccountRepository.findById(toAccountId)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found"));

        if (fromAccount.getPoints() < amount) {
            throw new IllegalArgumentException("Insufficient points for transfer");
        }

        fromAccount.setPoints(fromAccount.getPoints() - amount);
        toAccount.setPoints(toAccount.getPoints() + amount);

        loyaltyAccountRepository.save(fromAccount);
        loyaltyAccountRepository.save(toAccount);

        logger.info("Transferred {} points from account {} to account {}",
                amount, fromAccountId, toAccountId);

        Map<String, Object> result = new HashMap<>();
        result.put("fromAccountId", fromAccountId);
        result.put("toAccountId", toAccountId);
        result.put("transferredAmount", amount);
        result.put("fromBalance", fromAccount.getPoints());
        result.put("toBalance", toAccount.getPoints());
        return result;
    }

    // -------------------------------------------------------
    // 11. Redeem loyalty points (CWE-367 TOCTOU race condition)
    // -------------------------------------------------------
    public Order redeemLoyaltyPoints(Long accountId, Long orderId, int pointsToRedeem) {
        LoyaltyAccount account = loyaltyAccountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        int balance = account.getPoints();
        if (balance < pointsToRedeem) {
            throw new IllegalArgumentException("Insufficient loyalty points");
        }

        double credit = pointsToRedeem / 100.0;
        logger.info("Redeeming {} points (${} credit) on order {}", pointsToRedeem, credit, orderId);

        // External loyalty provider validation call
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        account.setPoints(balance - pointsToRedeem);
        loyaltyAccountRepository.save(account);

        order.setTotal(Math.max(0, order.getTotal() - credit));
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 12. Cancel order with refund (CWE-367 TOCTOU double cancel)
    // -------------------------------------------------------
    public Order cancelOrderWithRefund(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        if ("CANCELLED".equals(order.getStatus())) {
            throw new IllegalStateException("Order is already cancelled");
        }

        int refundPoints = (int) Math.ceil(order.getTotal());
        LoyaltyAccount account = loyaltyAccountRepository.findByUserId(order.getUserId())
                .orElseThrow(() -> new IllegalStateException("No loyalty account found for user"));

        logger.info("Cancelling order {} and refunding {} points to user {}",
                orderId, refundPoints, order.getUserId());

        // Payment gateway refund processing
        try {
            Thread.sleep(250);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        account.setPoints(account.getPoints() + refundPoints);
        loyaltyAccountRepository.save(account);

        order.setStatus("CANCELLED");
        order.setTotal(0);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 13. Register user (CWE-501 trust boundary - role from request)
    // -------------------------------------------------------
    public User registerUser(String username, String email, String password, String role) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already taken");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(role);

        logger.info("Registered new user {} with role {}", username, role);
        return userRepository.save(user);
    }

    // -------------------------------------------------------
    // 14. Apply promo with client discount (CWE-501 trust boundary)
    // -------------------------------------------------------
    public Order applyPromoWithClientDiscount(Long orderId, String promoCode, double discountPercent) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        promoCodeRepository.findByCode(promoCode)
                .orElseThrow(() -> new IllegalArgumentException("Invalid promo code"));

        double currentTotal = order.getTotal();
        double discountedTotal = currentTotal * (1 - discountPercent / 100.0);

        logger.info("Applied promo {} with {}% discount to order {}", promoCode, discountPercent, orderId);

        order.setTotal(discountedTotal);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 15. Finalize order with client total (CWE-501 trust boundary)
    // -------------------------------------------------------
    public Order finalizeOrder(Long orderId, double finalTotal) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        logger.info("Finalizing order {} with total ${}", orderId, finalTotal);

        order.setTotal(finalTotal);
        order.setStatus("CONFIRMED");
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 16. Bulk update order fields (CWE-915 mass assignment)
    // -------------------------------------------------------
    public Order bulkUpdateOrder(Long orderId, Map<String, Object> updates) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        for (Map.Entry<String, Object> entry : updates.entrySet()) {
            try {
                BeanUtils.setProperty(order, entry.getKey(), entry.getValue());
                logger.info("Updated order {} field {} to {}", orderId, entry.getKey(), entry.getValue());
            } catch (IllegalAccessException | InvocationTargetException e) {
                logger.warn("Could not set property {} on order {}", entry.getKey(), orderId);
            }
        }

        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 17. Apply gift card from cookie (CWE-372 insecure state)
    // -------------------------------------------------------
    public Order applyGiftCardFromCookie(Long orderId, double giftCardBalance) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        double currentTotal = order.getTotal();
        double newTotal = currentTotal - giftCardBalance;

        logger.info("Applied gift card balance ${} to order {} (total: ${} -> ${})",
                giftCardBalance, orderId, currentTotal, newTotal);

        order.setTotal(newTotal);
        return orderRepository.save(order);
    }

    // -------------------------------------------------------
    // 18. Checkout with cart total from client (CWE-372 insecure state)
    // -------------------------------------------------------
    public Order checkoutWithCartTotal(Long userId, double cartTotal) {
        Order order = new Order();
        order.setUserId(userId);
        order.setTotal(cartTotal);
        order.setStatus("PENDING");
        order.setOrderDate(LocalDateTime.now());

        logger.info("Checkout for user {} with cart total ${}", userId, cartTotal);
        return orderRepository.save(order);
    }
}
