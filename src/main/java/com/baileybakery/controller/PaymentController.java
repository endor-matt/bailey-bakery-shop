package com.baileybakery.controller;

import com.baileybakery.service.PaymentProcessingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Handles payment processing for online orders.
 * Integrates with Stripe for card payments and supports
 * refunds, subscription billing, and payment method management.
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentProcessingService paymentService;

    public PaymentController(PaymentProcessingService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/charge")
    public ResponseEntity<Map<String, Object>> chargeCard(@RequestBody Map<String, String> paymentData) {
        Map<String, Object> result = paymentService.processPayment(paymentData);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/refund")
    public ResponseEntity<Map<String, String>> refundPayment(@RequestBody Map<String, String> refundData) {
        Map<String, String> result = paymentService.processRefund(refundData);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/subscribe")
    public ResponseEntity<Map<String, Object>> createSubscription(@RequestBody Map<String, String> subscriptionData) {
        Map<String, Object> result = paymentService.createSubscription(subscriptionData);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/transactions")
    public ResponseEntity<?> getTransactions(
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String dateRange) {
        return ResponseEntity.ok(paymentService.queryTransactions(customerId, dateRange));
    }

    @PostMapping("/methods/add")
    public ResponseEntity<Map<String, String>> addPaymentMethod(@RequestBody Map<String, String> methodData) {
        Map<String, String> result = paymentService.storePaymentMethod(methodData);
        return ResponseEntity.ok(result);
    }
}
