package com.baileybakery.controller;

import com.baileybakery.model.LoyaltyAccount;
import com.baileybakery.model.Order;
import com.baileybakery.model.User;
import com.baileybakery.service.BusinessLogicService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BusinessLogicController {

    private final BusinessLogicService businessLogicService;

    public BusinessLogicController(BusinessLogicService businessLogicService) {
        this.businessLogicService = businessLogicService;
    }

    // 1. Update order status directly from request body
    @PutMapping("/orders/{orderId}/status")
    public Order updateOrderStatus(@PathVariable Long orderId,
                                   @RequestBody Map<String, String> request) {
        String status = request.get("status");
        return businessLogicService.updateOrderStatus(orderId, status);
    }

    // 2. Apply promo code to order
    @PostMapping("/orders/{orderId}/apply-promo")
    public Order applyPromoCode(@PathVariable Long orderId,
                                @RequestBody Map<String, String> request) {
        String promoCode = request.get("promoCode");
        return businessLogicService.applyPromoCode(orderId, promoCode);
    }

    // 3. Place order with quantity
    @PostMapping("/orders/place")
    public Order placeOrder(@RequestBody Map<String, Object> request) {
        Long recipeId = Long.valueOf(request.get("recipeId").toString());
        int quantity = Integer.parseInt(request.get("quantity").toString());
        Long userId = Long.valueOf(request.get("userId").toString());
        return businessLogicService.placeOrder(recipeId, quantity, userId);
    }

    // 4. Confirm payment for order
    @PostMapping("/orders/{orderId}/confirm-payment")
    public Order confirmPayment(@PathVariable Long orderId,
                                @RequestBody Map<String, Object> request) {
        double paymentAmount = Double.parseDouble(request.get("paymentAmount").toString());
        return businessLogicService.confirmPayment(orderId, paymentAmount);
    }

    // 5. Process refund to specified destination
    @PostMapping("/orders/{orderId}/refund")
    public Map<String, Object> processRefund(@PathVariable Long orderId,
                                             @RequestBody Map<String, String> request) {
        String refundDestination = request.get("refundDestination");
        return businessLogicService.processRefund(orderId, refundDestination);
    }

    // 6. Apply promo with client-supplied timestamp for expiry check
    @PostMapping("/orders/{orderId}/apply-promo-timed")
    public Order applyPromoWithTimestamp(@PathVariable Long orderId,
                                        @RequestBody Map<String, String> request) {
        String promoCode = request.get("promoCode");
        LocalDate clientTimestamp = LocalDate.parse(request.get("clientTimestamp"));
        return businessLogicService.applyPromoWithTimestamp(orderId, promoCode, clientTimestamp);
    }

    // 7. View order history for any user
    @GetMapping("/users/{userId}/orders")
    public List<Order> getUserOrderHistory(@PathVariable Long userId) {
        return businessLogicService.getUserOrderHistory(userId);
    }

    // 8. Adjust loyalty account balance
    @PostMapping("/loyalty/{accountId}/adjust")
    public LoyaltyAccount adjustLoyaltyBalance(@PathVariable Long accountId,
                                               @RequestBody Map<String, Object> request) {
        int adjustment = Integer.parseInt(request.get("adjustment").toString());
        return businessLogicService.adjustLoyaltyBalance(accountId, adjustment);
    }

    // 9. Delete a review
    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long reviewId) {
        businessLogicService.deleteReview(reviewId);
        return ResponseEntity.noContent().build();
    }

    // 10. Transfer loyalty points between accounts
    @PostMapping("/loyalty/transfer")
    public Map<String, Object> transferLoyaltyPoints(@RequestBody Map<String, Object> request) {
        Long fromAccountId = Long.valueOf(request.get("fromAccountId").toString());
        Long toAccountId = Long.valueOf(request.get("toAccountId").toString());
        int amount = Integer.parseInt(request.get("amount").toString());
        return businessLogicService.transferLoyaltyPoints(fromAccountId, toAccountId, amount);
    }

    // 11. Redeem loyalty points on an order
    @PostMapping("/loyalty/{accountId}/redeem")
    public Order redeemLoyaltyPoints(@PathVariable Long accountId,
                                     @RequestBody Map<String, Object> request) {
        Long orderId = Long.valueOf(request.get("orderId").toString());
        int pointsToRedeem = Integer.parseInt(request.get("pointsToRedeem").toString());
        return businessLogicService.redeemLoyaltyPoints(accountId, orderId, pointsToRedeem);
    }

    // 12. Cancel order and get refund
    @PostMapping("/orders/{orderId}/cancel")
    public Order cancelOrderWithRefund(@PathVariable Long orderId) {
        return businessLogicService.cancelOrderWithRefund(orderId);
    }

    // 13. Register new user
    @PostMapping("/users/register")
    public User registerUser(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String email = request.get("email");
        String password = request.get("password");
        String role = request.get("role");
        return businessLogicService.registerUser(username, email, password, role);
    }

    // 14. Apply promo with client-supplied discount percentage
    @PostMapping("/orders/{orderId}/apply-promo-custom")
    public Order applyPromoWithClientDiscount(@PathVariable Long orderId,
                                             @RequestBody Map<String, Object> request) {
        String promoCode = request.get("promoCode").toString();
        double discountPercent = Double.parseDouble(request.get("discountPercent").toString());
        return businessLogicService.applyPromoWithClientDiscount(orderId, promoCode, discountPercent);
    }

    // 15. Finalize order with client-supplied total
    @PostMapping("/orders/{orderId}/finalize")
    public Order finalizeOrder(@PathVariable Long orderId,
                               @RequestBody Map<String, Object> request) {
        double finalTotal = Double.parseDouble(request.get("finalTotal").toString());
        return businessLogicService.finalizeOrder(orderId, finalTotal);
    }

    // 16. Bulk update order fields
    @PatchMapping("/orders/{orderId}")
    public Order bulkUpdateOrder(@PathVariable Long orderId,
                                 @RequestBody Map<String, Object> updates) {
        return businessLogicService.bulkUpdateOrder(orderId, updates);
    }

    // 17. Apply gift card balance from cookie
    @PostMapping("/orders/{orderId}/apply-gift-card")
    public Order applyGiftCard(@PathVariable Long orderId,
                               @CookieValue("giftCardBalance") double giftCardBalance) {
        return businessLogicService.applyGiftCardFromCookie(orderId, giftCardBalance);
    }

    // 18. Checkout with cart total from client
    @PostMapping("/checkout")
    public Order checkout(@RequestBody Map<String, Object> request) {
        Long userId = Long.valueOf(request.get("userId").toString());
        double cartTotal = Double.parseDouble(request.get("cartTotal").toString());
        return businessLogicService.checkoutWithCartTotal(userId, cartTotal);
    }
}
