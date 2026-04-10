package com.baileybakery.service;

import com.baileybakery.model.*;
import com.baileybakery.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BusinessLogicService {

    private static final Logger logger = LoggerFactory.getLogger(BusinessLogicService.class);

    private static final int BULK_DISCOUNT_THRESHOLD = 100;
    private static final double BULK_DISCOUNT_RATE = 0.20;
    private static final int REFERRAL_BONUS_POINTS = 500;
    private static final int PREMIUM_TIER_THRESHOLD = 1000;

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final ReviewRepository reviewRepository;
    private final RecipeRepository recipeRepository;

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
    }

    /**
     * Redeem loyalty points for a dollar credit on an order.
     * 100 points = $1.00 credit.
     */
    public Order redeemPoints(Long accountId, Long orderId, int pointsToRedeem) {
        LoyaltyAccount account = loyaltyAccountRepository.findById(accountId).orElseThrow();
        Order order = orderRepository.findById(orderId).orElseThrow();

        if (account.getPoints() < pointsToRedeem) {
            throw new IllegalArgumentException("Insufficient loyalty points");
        }

        double credit = pointsToRedeem / 100.0;

        // Simulate processing delay for point validation against external loyalty provider
        try {
            Thread.sleep(150);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        account.setPoints(account.getPoints() - pointsToRedeem);
        loyaltyAccountRepository.save(account);

        order.setTotal(Math.max(0, order.getTotal() - credit));
        return orderRepository.save(order);
    }

    /**
     * Transfer loyalty points between accounts (e.g., family sharing).
     */
    public Map<String, Object> transferGiftCard(Long fromAccountId, Long toAccountId, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }

        LoyaltyAccount fromAccount = loyaltyAccountRepository.findById(fromAccountId).orElseThrow();
        LoyaltyAccount toAccount = loyaltyAccountRepository.findById(toAccountId).orElseThrow();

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

    /**
     * Cancel an order and process a refund back to the customer's loyalty account.
     */
    public Order cancelAndRefund(Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow();

        if ("CANCELLED".equals(order.getStatus())) {
            throw new IllegalStateException("Order is already cancelled");
        }

        // Calculate refund points (1 point per dollar spent)
        int refundPoints = (int) Math.ceil(order.getTotal());

        LoyaltyAccount account = loyaltyAccountRepository.findByUserId(order.getUserId())
                .orElseThrow(() -> new IllegalStateException("No loyalty account found"));

        // Process refund through payment gateway
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        account.setPoints(account.getPoints() + refundPoints);
        loyaltyAccountRepository.save(account);

        order.setStatus("CANCELLED");
        order.setTotal(0);
        return orderRepository.save(order);
    }

    /**
     * Apply multiple promo codes to an order. Each discount is applied
     * sequentially to the running total.
     */
    public Order applyMultiplePromoCodes(Long orderId, List<String> codes) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        double runningTotal = order.getTotal();

        for (String code : codes) {
            PromoCode promo = promoCodeRepository.findByCode(code).orElseThrow();
            double discount = runningTotal * (promo.getDiscountPercent() / 100.0);
            runningTotal -= discount;
            logger.info("Applied promo {} ({}% off) to order {}. New total: {}",
                    code, promo.getDiscountPercent(), orderId, runningTotal);
        }

        order.setTotal(Math.max(0, runningTotal));
        return orderRepository.save(order);
    }

    /**
     * Process a friend referral. Awards bonus loyalty points to the referrer
     * when a new customer signs up using their referral.
     */
    public Map<String, Object> referFriend(Long referrerUserId, String referredEmail) {
        User referrer = userRepository.findById(referrerUserId).orElseThrow();

        // Check if the referred email is already registered
        if (userRepository.findByEmail(referredEmail).isPresent()) {
            throw new IllegalArgumentException("This email is already registered");
        }

        LoyaltyAccount referrerAccount = loyaltyAccountRepository.findByUserId(referrerUserId)
                .orElseThrow(() -> new IllegalStateException("Referrer has no loyalty account"));

        referrerAccount.setPoints(referrerAccount.getPoints() + REFERRAL_BONUS_POINTS);
        loyaltyAccountRepository.save(referrerAccount);

        logger.info("Referral bonus of {} points awarded to user {} for referring {}",
                REFERRAL_BONUS_POINTS, referrer.getUsername(), referredEmail);

        Map<String, Object> result = new HashMap<>();
        result.put("referrerUserId", referrerUserId);
        result.put("referredEmail", referredEmail);
        result.put("bonusPoints", REFERRAL_BONUS_POINTS);
        result.put("newBalance", referrerAccount.getPoints());
        return result;
    }

    /**
     * Edit a review's content and rating.
     */
    public Review editReview(Long reviewId, String newContent, int newRating) {
        Review review = reviewRepository.findById(reviewId).orElseThrow();

        if (newRating < 1 || newRating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }

        review.setContent(newContent);
        review.setRating(newRating);
        return reviewRepository.save(review);
    }

    /**
     * Split payment across multiple methods. Divides the order total
     * equally among the specified number of payment methods.
     */
    public Map<String, Object> splitPayment(Long orderId, int numberOfSplits) {
        Order order = orderRepository.findById(orderId).orElseThrow();

        if (numberOfSplits < 2 || numberOfSplits > 10) {
            throw new IllegalArgumentException("Number of splits must be between 2 and 10");
        }

        double splitAmount = order.getTotal() / numberOfSplits;
        // Round each split to 2 decimal places
        splitAmount = Math.floor(splitAmount * 100) / 100.0;

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("originalTotal", order.getTotal());
        result.put("numberOfSplits", numberOfSplits);
        result.put("amountPerSplit", splitAmount);
        result.put("totalCharged", splitAmount * numberOfSplits);

        // Mark order as paid with the split total
        order.setStatus("PAID");
        orderRepository.save(order);

        return result;
    }

    /**
     * Validate and apply a promotional code to an order.
     * Checks that the code exists and has remaining uses.
     */
    public Order validateAndApplyPromo(Long orderId, String code) {
        Order order = orderRepository.findById(orderId).orElseThrow();
        PromoCode promo = promoCodeRepository.findByCode(code).orElseThrow();

        if (promo.getUsesRemaining() <= 0) {
            throw new IllegalArgumentException("This promo code has been fully redeemed");
        }

        double discount = order.getTotal() * (promo.getDiscountPercent() / 100.0);
        order.setTotal(order.getTotal() - discount);

        promo.setUsesRemaining(promo.getUsesRemaining() - 1);
        promoCodeRepository.save(promo);

        return orderRepository.save(order);
    }

    /**
     * Place a bulk order with automatic volume discount.
     * Orders of 100+ items receive a 20% discount.
     */
    public Order bulkOrder(Long recipeId, int quantity, String customerName) {
        Recipe recipe = recipeRepository.findById(recipeId).orElseThrow();

        double unitPrice = recipe.getPrice();
        double total = unitPrice * quantity;

        if (quantity >= BULK_DISCOUNT_THRESHOLD) {
            total = total * (1 - BULK_DISCOUNT_RATE);
            logger.info("Bulk discount applied: {}% off for {} items", BULK_DISCOUNT_RATE * 100, quantity);
        }

        Order order = new Order();
        order.setRecipeId(recipeId);
        order.setQuantity(quantity);
        order.setTotal(total);
        order.setStatus("CONFIRMED");
        order.setOrderDate(LocalDateTime.now());
        order.setCustomerName(customerName);

        return orderRepository.save(order);
    }

    /**
     * Process a refund for a cancelled or returned order.
     * Refunds the order total to the specified payment method.
     */
    public Map<String, Object> processRefund(Long orderId, String refundPaymentMethod) {
        Order order = orderRepository.findById(orderId).orElseThrow();

        if (!"CANCELLED".equals(order.getStatus()) && !"RETURNED".equals(order.getStatus())) {
            throw new IllegalStateException("Only cancelled or returned orders can be refunded");
        }

        double refundAmount = order.getTotal();

        // Process refund to specified payment method
        logger.info("Processing refund of ${} for order {} to {}", refundAmount, orderId, refundPaymentMethod);

        order.setStatus("REFUNDED");
        order.setPaymentMethod(refundPaymentMethod);
        orderRepository.save(order);

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("refundAmount", refundAmount);
        result.put("refundMethod", refundPaymentMethod);
        result.put("status", "REFUNDED");
        return result;
    }

    /**
     * Check and update the loyalty tier for an account based on current point balance.
     * Premium tier is granted when points exceed the threshold.
     */
    public LoyaltyAccount checkTierStatus(Long accountId) {
        LoyaltyAccount account = loyaltyAccountRepository.findById(accountId).orElseThrow();

        if (account.getPoints() >= PREMIUM_TIER_THRESHOLD) {
            account.setTier("PREMIUM");
            logger.info("Account {} upgraded to PREMIUM tier with {} points",
                    accountId, account.getPoints());
        }

        return loyaltyAccountRepository.save(account);
    }
}
