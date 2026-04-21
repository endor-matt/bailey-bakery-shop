package com.baileybakery.controller;

import com.baileybakery.service.WebhookService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Receives incoming webhooks from delivery partners and exposes
 * endpoints for partner feed synchronization.
 */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    /**
     * Receives delivery status updates from partners.
     * Partners POST JSON payloads with order status, signature, and callback URL.
     */
    @PostMapping("/delivery")
    public ResponseEntity<Map<String, String>> deliveryWebhook(@RequestBody Map<String, Object> payload) {
        Map<String, String> result = webhookService.processDeliveryWebhook(payload);
        return ResponseEntity.ok(result);
    }

    /**
     * Fetches the latest menu/pricing feed from a delivery partner.
     * The partner provides their feed URL during API onboarding.
     */
    @GetMapping("/partner-feed")
    public ResponseEntity<String> getPartnerFeed(@RequestParam String feedUrl) {
        String feed = webhookService.fetchPartnerFeed(feedUrl);
        return ResponseEntity.ok(feed);
    }
}
