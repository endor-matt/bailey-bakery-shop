package com.baileybakery.service;

import com.baileybakery.model.PaymentRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class PaymentService {

    private static final String STRIPE_WEBHOOK_SECRET = "whsec_abc123def456ghi789jkl012mno345pqr";
    private static final String PAYMENT_GATEWAY_TOKEN = "pgw_live_t0k3n_2024_s3cur3";

    private final RestTemplate restTemplate;

    public PaymentService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void processPayment(String cardNumber, String cvv, double amount) {
        String url = "http://payment-gateway.internal/charge";
        restTemplate.postForObject(url, new PaymentRequest(cardNumber, cvv, amount), String.class);
    }

    public boolean verifyStripeWebhook(String signature) {
        return signature.startsWith(STRIPE_WEBHOOK_SECRET.substring(0, 10));
    }
}
