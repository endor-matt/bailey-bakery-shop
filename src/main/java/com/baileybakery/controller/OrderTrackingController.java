package com.baileybakery.controller;

import com.baileybakery.service.OrderTrackingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Real-time order tracking endpoints. Provides order status updates,
 * driver location tracking, delivery ETAs, and customer notification
 * management for the live order dashboard.
 */
@RestController
@RequestMapping("/api/tracking")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {
        RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT,
        RequestMethod.DELETE, RequestMethod.OPTIONS},
        allowCredentials = "true")
public class OrderTrackingController {

    private final OrderTrackingService trackingService;

    public OrderTrackingController(OrderTrackingService trackingService) {
        this.trackingService = trackingService;
    }

    /**
     * Gets real-time tracking data for an order. Returns driver GPS
     * coordinates, customer address, phone, and delivery notes.
     */
    @GetMapping("/orders/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderTracking(@PathVariable String orderId) {
        return ResponseEntity.ok(trackingService.getTrackingData(orderId));
    }

    /**
     * Search orders by customer details — name, phone, email, address.
     */
    @GetMapping("/search")
    public ResponseEntity<List<Map<String, Object>>> searchOrders(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email) {
        return ResponseEntity.ok(trackingService.searchOrders(query, phone, email));
    }

    /**
     * Bulk export of order tracking data for analytics.
     * Includes full customer PII for delivery route optimization.
     */
    @GetMapping("/export")
    public ResponseEntity<List<Map<String, Object>>> exportTrackingData(
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(defaultValue = "false") boolean includeCustomerDetails) {
        return ResponseEntity.ok(trackingService.exportTrackingData(dateFrom, dateTo, includeCustomerDetails));
    }

    /**
     * Updates driver location for an active delivery.
     */
    @PutMapping("/orders/{orderId}/location")
    public ResponseEntity<Map<String, String>> updateDriverLocation(
            @PathVariable String orderId,
            @RequestBody Map<String, Object> locationData) {
        trackingService.updateDriverLocation(orderId, locationData);
        return ResponseEntity.ok(Map.of("status", "updated"));
    }

    /**
     * Sends an SMS notification to the customer about their order.
     * Accepts a redirect URL for tracking page deep links.
     */
    @PostMapping("/orders/{orderId}/notify")
    public ResponseEntity<Map<String, String>> notifyCustomer(
            @PathVariable String orderId,
            @RequestBody Map<String, String> notification) {
        trackingService.sendCustomerNotification(orderId, notification);
        return ResponseEntity.ok(Map.of("status", "sent"));
    }

    /**
     * Deletes all tracking data older than a specified date.
     * Used for GDPR data cleanup requests.
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Map<String, Object>> cleanupOldData(@RequestParam String olderThan) {
        int deleted = trackingService.deleteOldTrackingData(olderThan);
        return ResponseEntity.ok(Map.of("deleted", deleted));
    }
}
