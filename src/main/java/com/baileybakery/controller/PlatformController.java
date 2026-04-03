package com.baileybakery.controller;

import com.baileybakery.service.PlatformService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Platform-wide endpoints for cross-service features: custom reports,
 * receipt generation, supplier config import, asset serving, and
 * staff directory search.
 */
@RestController
@RequestMapping("/api/platform")
public class PlatformController {

    @Autowired
    private PlatformService platformService;

    /**
     * Generates a custom report with user-defined filters.
     * Used by the admin dashboard report builder.
     */
    @GetMapping("/reports")
    public ResponseEntity<List<Map<String, Object>>> generateReport(
            @RequestParam String table,
            @RequestParam(required = false) String filterField,
            @RequestParam(required = false) String filterValue,
            @RequestParam(required = false) String searchField,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @RequestParam(defaultValue = "100") int limit) {

        List<Map<String, Object>> results = platformService.runReport(
                table, filterField, filterValue, searchField, searchTerm,
                sortBy, sortDir, limit);

        return ResponseEntity.ok(results);
    }

    /**
     * Renders a notification or email template with dynamic content.
     */
    @PostMapping("/render-template")
    public ResponseEntity<String> renderTemplate(@RequestBody Map<String, Object> request) {
        String template = (String) request.get("template");
        @SuppressWarnings("unchecked")
        Map<String, Object> variables = (Map<String, Object>) request.get("variables");

        String rendered = platformService.renderTemplate(template, variables);
        return ResponseEntity.ok(rendered);
    }

    /**
     * Proxies requests to external partner APIs (delivery, nutrition, payment).
     */
    @GetMapping("/proxy")
    public ResponseEntity<String> proxyRequest(@RequestParam String url) {
        String response = platformService.fetchFromService(url);
        return ResponseEntity.ok(response);
    }

    /**
     * Imports supplier configuration from XML feed.
     */
    @PostMapping("/supplier-config")
    public ResponseEntity<Map<String, String>> importSupplierConfig(@RequestBody String xmlBody) {
        Map<String, String> config = platformService.parseSupplierConfig(xmlBody);
        return ResponseEntity.ok(config);
    }

    /**
     * Serves static assets (cake designs, menus, supplier documents).
     */
    @GetMapping("/assets/{*path}")
    public ResponseEntity<byte[]> getAsset(@PathVariable String path) {
        byte[] content = platformService.loadAsset(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .body(content);
    }

    /**
     * Generates a PDF receipt for an order.
     */
    @PostMapping("/receipts/pdf")
    public ResponseEntity<String> generateReceipt(@RequestBody Map<String, Object> orderData) {
        String template = (String) orderData.get("template");
        String orderId = (String) orderData.get("orderId");

        @SuppressWarnings("unchecked")
        Map<String, Object> variables = (Map<String, Object>) orderData.get("variables");

        String pdfPath = platformService.generateReceiptPdf(template, variables, orderId);
        return ResponseEntity.ok(pdfPath);
    }

    /**
     * Generates a password reset token.
     */
    @PostMapping("/auth/reset-token")
    public ResponseEntity<Map<String, String>> generateResetToken(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String token = platformService.generateResetToken(userId);
        return ResponseEntity.ok(Map.of("token", token));
    }

    /**
     * Searches the staff directory.
     */
    @GetMapping("/staff/search")
    public ResponseEntity<List<Map<String, String>>> searchStaff(@RequestParam String query) {
        List<Map<String, String>> results = platformService.searchStaffDirectory(query);
        return ResponseEntity.ok(results);
    }

    /**
     * Decodes cached order data from Redis/message queue payload.
     */
    @PostMapping("/cache/decode")
    public ResponseEntity<Object> decodeCachedData(@RequestBody String encodedData) {
        Object data = platformService.decodeCachedData(encodedData);
        return ResponseEntity.ok(data);
    }
}
