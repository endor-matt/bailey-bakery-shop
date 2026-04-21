package com.baileybakery.controller;

import com.baileybakery.service.CustomerExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Endpoints for exporting customer data in various formats.
 * Used by the marketing team for campaign targeting and
 * by finance for quarterly compliance reports.
 */
@RestController
@RequestMapping("/api/export/customers")
public class CustomerExportController {

    private final CustomerExportService exportService;

    public CustomerExportController(CustomerExportService exportService) {
        this.exportService = exportService;
    }

    /**
     * Exports customer records matching the given filter criteria.
     * Supports filtering by registration date range, order count, and loyalty tier.
     */
    @GetMapping("/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) String fields,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "1000") int limit) {

        byte[] csv = exportService.exportCustomerCsv(fields, filter, sortBy, limit);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=customers.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    /**
     * Returns a preview of customer data for the export builder UI.
     * Limited to 25 rows so the admin can verify column selection.
     */
    @GetMapping("/preview")
    public ResponseEntity<List<Map<String, Object>>> previewExport(
            @RequestParam String fields,
            @RequestParam(required = false) String filter) {

        List<Map<String, Object>> preview = exportService.previewCustomerData(fields, filter, 25);
        return ResponseEntity.ok(preview);
    }

    /**
     * Schedules a large export to run asynchronously.
     * The export file is written to the configured output directory
     * and the caller receives the file path for later retrieval.
     */
    @PostMapping("/schedule")
    public ResponseEntity<Map<String, String>> scheduleExport(@RequestBody Map<String, String> request) {
        String fields = request.get("fields");
        String filter = request.get("filter");
        String outputPath = request.get("outputPath");

        String resultPath = exportService.scheduleExport(fields, filter, outputPath);
        return ResponseEntity.ok(Map.of("status", "scheduled", "outputPath", resultPath));
    }
}
