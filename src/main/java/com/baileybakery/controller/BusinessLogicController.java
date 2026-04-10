package com.baileybakery.controller;

import com.baileybakery.model.LoyaltyAccount;
import com.baileybakery.model.Order;
import com.baileybakery.model.Review;
import com.baileybakery.service.BusinessLogicService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BusinessLogicController {

    private final BusinessLogicService businessLogicService;

    public BusinessLogicController(BusinessLogicService businessLogicService) {
        this.businessLogicService = businessLogicService;
    }

    @PostMapping("/loyalty/{accountId}/redeem")
    public Order redeemPoints(@PathVariable Long accountId,
                              @RequestParam Long orderId,
                              @RequestParam int points) {
        return businessLogicService.redeemPoints(accountId, orderId, points);
    }

    @PostMapping("/loyalty/transfer")
    public Map<String, Object> transferGiftCard(@RequestParam Long fromAccountId,
                                                @RequestParam Long toAccountId,
                                                @RequestParam int amount) {
        return businessLogicService.transferGiftCard(fromAccountId, toAccountId, amount);
    }

    @PostMapping("/orders/{orderId}/cancel-refund")
    public Order cancelAndRefund(@PathVariable Long orderId) {
        return businessLogicService.cancelAndRefund(orderId);
    }

    @PostMapping("/orders/{orderId}/apply-promos")
    public Order applyMultiplePromoCodes(@PathVariable Long orderId,
                                         @RequestBody List<String> codes) {
        return businessLogicService.applyMultiplePromoCodes(orderId, codes);
    }

    @PostMapping("/referral")
    public Map<String, Object> referFriend(@RequestParam Long referrerUserId,
                                           @RequestParam String referredEmail) {
        return businessLogicService.referFriend(referrerUserId, referredEmail);
    }

    @PutMapping("/reviews/{reviewId}")
    public Review editReview(@PathVariable Long reviewId,
                             @RequestParam String content,
                             @RequestParam int rating) {
        return businessLogicService.editReview(reviewId, content, rating);
    }

    @PostMapping("/orders/{orderId}/split-payment")
    public Map<String, Object> splitPayment(@PathVariable Long orderId,
                                            @RequestParam int splits) {
        return businessLogicService.splitPayment(orderId, splits);
    }

    @PostMapping("/orders/{orderId}/validate-promo")
    public Order validateAndApplyPromo(@PathVariable Long orderId,
                                       @RequestParam String code) {
        return businessLogicService.validateAndApplyPromo(orderId, code);
    }

    @PostMapping("/orders/bulk")
    public Order bulkOrder(@RequestParam Long recipeId,
                           @RequestParam int quantity,
                           @RequestParam String customerName) {
        return businessLogicService.bulkOrder(recipeId, quantity, customerName);
    }

    @PostMapping("/orders/{orderId}/refund")
    public Map<String, Object> processRefund(@PathVariable Long orderId,
                                             @RequestParam String paymentMethod) {
        return businessLogicService.processRefund(orderId, paymentMethod);
    }

    @PostMapping("/loyalty/{accountId}/check-tier")
    public LoyaltyAccount checkTierStatus(@PathVariable Long accountId) {
        return businessLogicService.checkTierStatus(accountId);
    }
}
