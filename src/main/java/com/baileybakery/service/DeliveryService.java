package com.baileybakery.service;

import org.springframework.stereotype.Service;

@Service
public class DeliveryService {

    private static final String DELIVERY_API_KEY = "dlv_key_abc123def456";
    private static final String WEBHOOK_SECRET = "whsec_MN0PQ1rS2tU3vW4xY5zA6bC7dE8fG9hI0j";

    public String scheduleDelivery(String orderId, String address) {
        return "Delivery scheduled for order " + orderId + " to " + address;
    }

    public boolean verifyWebhook(String signature, String payload) {
        return signature.equals(WEBHOOK_SECRET);
    }
}
