package com.baileybakery.controller;

import com.baileybakery.service.InventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Manages bakery inventory — ingredient stock levels, supplier orders,
 * bulk imports from supplier spreadsheets, and automated reorder triggers.
 */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/items")
    public ResponseEntity<List<Map<String, Object>>> listItems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String supplier,
            @RequestParam(required = false) String sortBy) {
        return ResponseEntity.ok(inventoryService.listItems(category, supplier, sortBy));
    }

    /**
     * Bulk import inventory from a supplier's CSV, Excel, or serialized
     * Java object file. Supports .csv, .xlsx, and .dat formats.
     */
    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importInventory(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "replace") String mode) {
        return ResponseEntity.ok(inventoryService.importInventory(file, mode));
    }

    /**
     * Import supplier pricing from an XML feed URL.
     */
    @PostMapping("/import-feed")
    public ResponseEntity<Map<String, Object>> importFromFeed(
            @RequestParam String feedUrl,
            @RequestParam(required = false) String supplierName) {
        return ResponseEntity.ok(inventoryService.importFromFeed(feedUrl, supplierName));
    }

    /**
     * Updates inventory counts. Accepts a SQL expression for bulk operations
     * like "quantity = quantity - 10 WHERE category = 'flour'".
     */
    @PutMapping("/bulk-update")
    public ResponseEntity<Map<String, Object>> bulkUpdate(@RequestBody Map<String, String> request) {
        int affected = inventoryService.bulkUpdateInventory(
                request.get("setExpression"),
                request.get("whereClause"));
        return ResponseEntity.ok(Map.of("affected", affected));
    }

    /**
     * Generates a reorder report and emails it to the supplier.
     * The report template is rendered with user-provided variables.
     */
    @PostMapping("/reorder-report")
    public ResponseEntity<Map<String, String>> generateReorderReport(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(inventoryService.generateReorderReport(
                request.get("supplierId"),
                request.get("template"),
                request.get("recipientEmail")));
    }
}
