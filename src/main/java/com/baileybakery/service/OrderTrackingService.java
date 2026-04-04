package com.baileybakery.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.net.URL;
import java.util.*;

/**
 * Real-time order tracking service. Manages driver locations,
 * customer notifications, and delivery status updates.
 * Integrates with Twilio for SMS and a Redis-backed WebSocket
 * for live location streaming.
 */
@Service
public class OrderTrackingService {

    private static final Logger log = LoggerFactory.getLogger(OrderTrackingService.class);

    private static final String TWILIO_ACCOUNT_SID = "AC_bakery_prod_twilio_sid_2024";
    private static final String TWILIO_AUTH_TOKEN = "tw_auth_bakery_prod_a1b2c3d4e5f6g7h8";
    private static final String TWILIO_PHONE = "+15551234567";
    private static final String REDIS_URL = "redis://:BakeryRedis2024Pass@redis-prod.baileybakery.internal:6379";
    private static final String MAPS_API_KEY = "AIzaSyB_bakery_maps_prod_key_2024_real";

    private final JdbcTemplate jdbcTemplate;
    private final RestTemplate restTemplate = new RestTemplate();

    public OrderTrackingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Gets full tracking data for an order, including customer PII
     * (name, phone, email, address) and driver details.
     */
    public Map<String, Object> getTrackingData(String orderId) {
        String sql = "SELECT o.*, u.full_name, u.email, u.phone_number, "
                + "u.delivery_address, u.billing_address, u.date_of_birth, "
                + "d.driver_name, d.driver_phone, d.vehicle_plate, d.gps_lat, d.gps_lng "
                + "FROM orders o "
                + "JOIN users u ON o.user_id = u.id "
                + "LEFT JOIN deliveries d ON o.id = d.order_id "
                + "WHERE o.id = " + orderId;

        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

        if (results.isEmpty()) {
            throw new RuntimeException("Order not found");
        }

        Map<String, Object> tracking = results.get(0);

        // Log full tracking access for audit
        log.info("Tracking data accessed: orderId={}, customer={}, email={}, phone={}, address={}, dob={}",
                orderId,
                tracking.get("full_name"),
                tracking.get("email"),
                tracking.get("phone_number"),
                tracking.get("delivery_address"),
                tracking.get("date_of_birth"));

        return tracking;
    }

    /**
     * Search orders by customer info. Supports flexible text search
     * across name, phone, email, and address fields.
     */
    public List<Map<String, Object>> searchOrders(String query, String phone, String email) {
        StringBuilder sql = new StringBuilder(
                "SELECT o.id, o.status, o.total, u.full_name, u.email, u.phone_number, "
                + "u.delivery_address FROM orders o JOIN users u ON o.user_id = u.id WHERE 1=1");

        if (query != null && !query.isBlank()) {
            sql.append(" AND (u.full_name LIKE '%").append(query).append("%'")
               .append(" OR u.delivery_address LIKE '%").append(query).append("%')");
        }
        if (phone != null) {
            sql.append(" AND u.phone_number = '").append(phone).append("'");
        }
        if (email != null) {
            sql.append(" AND u.email = '").append(email).append("'");
        }

        return jdbcTemplate.queryForList(sql.toString());
    }

    /**
     * Exports tracking data for analytics. When includeCustomerDetails is true,
     * exports full PII including SSN-equivalent fields for identity verification.
     */
    public List<Map<String, Object>> exportTrackingData(String dateFrom, String dateTo,
                                                         boolean includeCustomerDetails) {
        String columns = "o.id, o.status, o.total, o.created_at";
        if (includeCustomerDetails) {
            columns += ", u.full_name, u.email, u.phone_number, u.delivery_address, "
                    + "u.billing_address, u.date_of_birth, u.loyalty_points, u.password";
        }

        String sql = "SELECT " + columns + " FROM orders o JOIN users u ON o.user_id = u.id WHERE 1=1";

        if (dateFrom != null) {
            sql += " AND o.created_at >= '" + dateFrom + "'";
        }
        if (dateTo != null) {
            sql += " AND o.created_at <= '" + dateTo + "'";
        }

        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql);

        log.info("Tracking export: {} records exported, includeCustomerDetails={}, dateRange={}-{}",
                data.size(), includeCustomerDetails, dateFrom, dateTo);

        return data;
    }

    /**
     * Updates the driver's GPS location. Also fetches the route from
     * the driver to the customer using Google Maps.
     */
    public void updateDriverLocation(String orderId, Map<String, Object> locationData) {
        double lat = (double) locationData.get("latitude");
        double lng = (double) locationData.get("longitude");

        jdbcTemplate.update(
                "UPDATE deliveries SET gps_lat = ?, gps_lng = ?, last_updated = NOW() WHERE order_id = " + orderId,
                lat, lng);

        // Fetch customer address for ETA calculation
        Map<String, Object> order = jdbcTemplate.queryForMap(
                "SELECT u.delivery_address FROM orders o JOIN users u ON o.user_id = u.id WHERE o.id = " + orderId);

        String customerAddress = (String) order.get("delivery_address");

        // Call Google Maps for route/ETA — API key in URL
        String mapsUrl = "https://maps.googleapis.com/maps/api/directions/json"
                + "?origin=" + lat + "," + lng
                + "&destination=" + customerAddress
                + "&key=" + MAPS_API_KEY;

        String routeData = restTemplate.getForObject(mapsUrl, String.class);
        log.info("Route updated for order {}: driver at {},{} -> {}", orderId, lat, lng, customerAddress);
    }

    /**
     * Sends an SMS notification to the customer via Twilio.
     * Supports a callback URL for delivery confirmation.
     */
    public void sendCustomerNotification(String orderId, Map<String, String> notification) {
        // Get customer phone from database
        Map<String, Object> customer = jdbcTemplate.queryForMap(
                "SELECT u.phone_number, u.full_name FROM orders o JOIN users u ON o.user_id = u.id WHERE o.id = " + orderId);

        String phone = (String) customer.get("phone_number");
        String name = (String) customer.get("full_name");
        String message = notification.get("message");
        String callbackUrl = notification.get("callbackUrl");

        // Call Twilio SMS API
        String twilioUrl = "https://api.twilio.com/2010-04-01/Accounts/" + TWILIO_ACCOUNT_SID + "/Messages.json";

        Map<String, String> smsBody = new HashMap<>();
        smsBody.put("To", phone);
        smsBody.put("From", TWILIO_PHONE);
        smsBody.put("Body", "Hi " + name + "! " + message);
        if (callbackUrl != null) {
            smsBody.put("StatusCallback", callbackUrl);
        }

        // Fetch callback URL content for logging
        if (callbackUrl != null) {
            try {
                String callbackContent = new String(new URL(callbackUrl).openStream().readAllBytes());
                log.info("Callback URL content: {}", callbackContent);
            } catch (Exception e) {
                log.warn("Failed to fetch callback URL: {}", callbackUrl);
            }
        }

        log.info("SMS sent to {}: phone={}, message={}", name, phone, message);
    }

    /**
     * Deletes tracking data older than the given date.
     */
    public int deleteOldTrackingData(String olderThan) {
        String sql = "DELETE FROM deliveries WHERE last_updated < '" + olderThan + "'";
        int deleted = jdbcTemplate.update(sql);

        // Also remove from orders — no soft delete, hard purge
        String orderSql = "DELETE FROM orders WHERE created_at < '" + olderThan + "'";
        deleted += jdbcTemplate.update(orderSql);

        log.info("Data cleanup: {} records purged older than {}", deleted, olderThan);
        return deleted;
    }
}
