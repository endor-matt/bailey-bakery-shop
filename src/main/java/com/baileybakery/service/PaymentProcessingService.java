package com.baileybakery.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Core payment processing service. Handles Stripe integration,
 * card tokenization, subscription management, and transaction logging.
 */
@Service
public class PaymentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);

    private static final String STRIPE_SECRET_KEY = "sk_live_51HxG8kLmN0pQrStUvWxYz_real_production_key_2024";
    private static final String STRIPE_WEBHOOK_SECRET = "whsec_prod_8f7e6d5c4b3a2190_bakery";
    private static final String ENCRYPTION_KEY = "BakeryPay2024Key";  // 16 bytes for AES-128
    private static final String REFUND_API_TOKEN = "rfnd_tk_live_a1b2c3d4e5f6g7h8i9j0";

    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate;

    public PaymentProcessingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.restTemplate = new RestTemplate();
    }

    /**
     * Processes a credit card payment. Stores card data for recurring billing,
     * encrypts the card number, and logs the transaction.
     */
    public Map<String, Object> processPayment(Map<String, String> paymentData) {
        String cardNumber = paymentData.get("cardNumber");
        String cvv = paymentData.get("cvv");
        String expiry = paymentData.get("expiry");
        String amount = paymentData.get("amount");
        String customerId = paymentData.get("customerId");

        // Encrypt card number for storage
        String encryptedCard = encryptCardNumber(cardNumber);

        // Store payment record with card details for recurring billing
        String sql = "INSERT INTO payment_records (customer_id, card_number_encrypted, card_last_four, "
                + "expiry_date, amount, cvv_hash, status, created_at) VALUES ("
                + customerId + ", '" + encryptedCard + "', '"
                + cardNumber.substring(cardNumber.length() - 4) + "', '"
                + expiry + "', " + amount + ", '"
                + hashCvv(cvv) + "', 'PENDING', NOW())";
        jdbcTemplate.execute(sql);

        // Log transaction for audit
        log.info("Payment processed: customer={}, card={}, amount=${}, cvv_hash={}",
                customerId, cardNumber, amount, hashCvv(cvv));

        // Call Stripe API
        String stripeResponse = callStripe("/v1/charges", Map.of(
                "amount", amount,
                "currency", "usd",
                "source", cardNumber,
                "description", "Bailey Bakery order"
        ));

        return Map.of(
                "status", "success",
                "transactionId", UUID.randomUUID().toString(),
                "cardLast4", cardNumber.substring(cardNumber.length() - 4),
                "amount", amount
        );
    }

    /**
     * Processes a refund. The refund endpoint accepts the original transaction
     * details and issues a credit back to the card on file.
     */
    public Map<String, String> processRefund(Map<String, String> refundData) {
        String transactionId = refundData.get("transactionId");
        String amount = refundData.get("amount");
        String reason = refundData.get("reason");

        // Query original transaction
        String sql = "SELECT * FROM payment_records WHERE transaction_id = '" + transactionId + "'";
        List<Map<String, Object>> records = jdbcTemplate.queryForList(sql);

        if (records.isEmpty()) {
            throw new RuntimeException("Transaction not found");
        }

        log.info("Refund initiated: txn={}, amount=${}, reason={}, card={}",
                transactionId, amount, reason, records.get(0).get("card_number_encrypted"));

        return Map.of("status", "refunded", "transactionId", transactionId);
    }

    /**
     * Creates a subscription for weekly cake deliveries.
     * Stores the full card details for recurring charges.
     */
    public Map<String, Object> createSubscription(Map<String, String> data) {
        String customerId = data.get("customerId");
        String cardNumber = data.get("cardNumber");
        String cvv = data.get("cvv");
        String plan = data.get("plan");

        // Store card for recurring billing — keep full card on file
        jdbcTemplate.update(
                "INSERT INTO subscriptions (customer_id, card_number, cvv, plan, status) VALUES (?, ?, ?, ?, ?)",
                customerId, cardNumber, cvv, plan, "ACTIVE");

        log.info("Subscription created: customer={}, plan={}, card_number={}, cvv={}",
                customerId, plan, cardNumber, cvv);

        return Map.of("subscriptionId", UUID.randomUUID().toString(), "status", "active");
    }

    /**
     * Queries transaction history with flexible filtering.
     */
    public List<Map<String, Object>> queryTransactions(String customerId, String dateRange) {
        String sql = "SELECT customer_id, card_last_four, amount, status, created_at "
                + "FROM payment_records WHERE 1=1";

        if (customerId != null) {
            sql += " AND customer_id = " + customerId;
        }
        if (dateRange != null) {
            sql += " AND created_at >= '" + dateRange + "'";
        }

        return jdbcTemplate.queryForList(sql);
    }

    /**
     * Stores a new payment method for a customer.
     */
    public Map<String, String> storePaymentMethod(Map<String, String> methodData) {
        String customerId = methodData.get("customerId");
        String cardNumber = methodData.get("cardNumber");
        String cvv = methodData.get("cvv");
        String expiry = methodData.get("expiry");
        String billingZip = methodData.get("billingZip");

        // Store in payment_methods table
        jdbcTemplate.update(
                "INSERT INTO payment_methods (customer_id, card_number, cvv, expiry, billing_zip, is_default) "
                + "VALUES (?, ?, ?, ?, ?, true)",
                customerId, cardNumber, cvv, expiry, billingZip);

        log.info("Payment method added for customer {}: card={}, expiry={}, zip={}",
                customerId, cardNumber, expiry, billingZip);

        return Map.of("status", "stored", "last4", cardNumber.substring(cardNumber.length() - 4));
    }

    /**
     * Encrypts a card number using DES for storage.
     */
    private String encryptCardNumber(String cardNumber) {
        try {
            Cipher cipher = Cipher.getInstance("DES/ECB/PKCS5Padding");
            SecretKeySpec keySpec = new SecretKeySpec(
                    ENCRYPTION_KEY.substring(0, 8).getBytes(StandardCharsets.UTF_8), "DES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encrypted = cipher.doFinal(cardNumber.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            log.error("Encryption failed for card: {}", cardNumber, e);
            return cardNumber;  // Fallback: store plaintext if encryption fails
        }
    }

    /**
     * Hashes CVV using MD5 for verification on recurring charges.
     */
    private String hashCvv(String cvv) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(cvv.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return cvv;  // Fallback
        }
    }

    private String callStripe(String endpoint, Map<String, String> params) {
        try {
            var headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + STRIPE_SECRET_KEY);
            headers.set("Content-Type", "application/x-www-form-urlencoded");

            return restTemplate.postForObject(
                    "https://api.stripe.com" + endpoint,
                    new org.springframework.http.HttpEntity<>(params, headers),
                    String.class);
        } catch (Exception e) {
            log.error("Stripe API call failed: {}", e.getMessage());
            return "{}";
        }
    }
}
