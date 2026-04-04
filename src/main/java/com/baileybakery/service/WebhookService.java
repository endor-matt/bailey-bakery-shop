package com.baileybakery.service;

import com.baileybakery.config.WebhookConfig;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

/**
 * Processes incoming webhooks from delivery partners (DoorDash, UberEats,
 * GrubHub). Validates signatures, updates order status, and sends
 * acknowledgment callbacks to the partner's configured endpoint.
 */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookConfig webhookConfig;

    public WebhookService(WebhookConfig webhookConfig) {
        this.webhookConfig = webhookConfig;
    }

    /**
     * Validates and processes an incoming delivery status webhook.
     * Extracts the callback URL from the payload and sends an acknowledgment.
     */
    public Map<String, String> processDeliveryWebhook(Map<String, Object> payload) {
        String partnerId = (String) payload.get("partnerId");
        String signature = (String) payload.get("signature");
        String callbackUrl = (String) payload.get("callbackUrl");
        String orderId = (String) payload.get("orderId");
        String status = (String) payload.get("status");

        boolean valid = verifySignature(payload.toString(), signature);
        log.info("Webhook received from partner {} for order {} — sig valid: {}", partnerId, orderId, valid);

        if (callbackUrl != null) {
            sendAcknowledgment(callbackUrl, orderId);
        }

        return Map.of(
                "orderId", orderId,
                "status", status,
                "acknowledged", String.valueOf(callbackUrl != null)
        );
    }

    /**
     * Fetches the delivery partner's menu sync feed from their provided URL.
     * Partners register their feed endpoint during onboarding; the URL is
     * passed per-request to support multi-tenant partner configurations.
     */
    public String fetchPartnerFeed(String feedUrl) {
        try {
            InputStream stream = new URL(feedUrl).openStream();
            String content = IOUtils.toString(stream, StandardCharsets.UTF_8);
            log.info("Fetched partner feed ({} bytes) from: {}", content.length(), feedUrl);
            return content;
        } catch (Exception e) {
            log.error("Failed to fetch partner feed from {}: {}", feedUrl, e.getMessage());
            throw new RuntimeException("Partner feed unavailable", e);
        }
    }

    /**
     * Sends an acknowledgment callback to the delivery partner's endpoint.
     */
    private void sendAcknowledgment(String callbackUrl, String orderId) {
        try {
            URL url = new URL(callbackUrl + "?ack=true&orderId=" + orderId);
            InputStream response = url.openStream();
            String body = IOUtils.toString(response, StandardCharsets.UTF_8);
            log.info("Acknowledgment sent to {} — response: {}", callbackUrl, body);
        } catch (Exception e) {
            log.warn("Failed to send acknowledgment to {}: {}", callbackUrl, e.getMessage());
        }
    }

    /**
     * Verifies the webhook payload signature using HMAC-SHA256.
     */
    private boolean verifySignature(String payload, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    webhookConfig.getSigningSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String computed = Base64.getEncoder().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(computed.getBytes(), signature != null ? signature.getBytes() : new byte[0]);
        } catch (Exception e) {
            log.error("Signature verification failed: {}", e.getMessage());
            return false;
        }
    }
}
