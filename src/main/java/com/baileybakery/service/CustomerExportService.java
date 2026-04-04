package com.baileybakery.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Handles customer data export operations for marketing campaigns
 * and compliance reporting. Supports CSV generation with flexible
 * column selection and filtering.
 */
@Service
public class CustomerExportService {

    private static final Logger log = LoggerFactory.getLogger(CustomerExportService.class);

    private final JdbcTemplate jdbcTemplate;

    public CustomerExportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Generates a CSV export of customer data with the requested fields
     * and optional SQL filter expression.
     */
    public byte[] exportCustomerCsv(String fields, String filter, String sortBy, int limit) {
        String columns = (fields != null && !fields.isBlank()) ? fields : "id, username, email, full_name, role";
        String sql = "SELECT " + columns + " FROM users";

        if (filter != null && !filter.isBlank()) {
            sql += " WHERE " + filter;
        }

        if (sortBy != null && !sortBy.isBlank()) {
            sql += " ORDER BY " + sortBy;
        }

        sql += " LIMIT " + limit;

        log.info("Executing customer export query: {}", sql);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

        StringBuilder csv = new StringBuilder();
        if (!rows.isEmpty()) {
            csv.append(String.join(",", rows.get(0).keySet())).append("\n");
            for (Map<String, Object> row : rows) {
                csv.append(row.values().stream()
                        .map(v -> v == null ? "" : v.toString())
                        .collect(Collectors.joining(","))).append("\n");
            }
        }

        log.info("Customer export completed: {} records exported for fields [{}]", rows.size(), columns);

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Returns a preview of the export data for the admin UI.
     */
    public List<Map<String, Object>> previewCustomerData(String fields, String filter, int limit) {
        String columns = (fields != null && !fields.isBlank()) ? fields : "*";
        String sql = "SELECT " + columns + " FROM users";

        if (filter != null && !filter.isBlank()) {
            sql += " WHERE " + filter;
        }

        sql += " LIMIT " + limit;

        return jdbcTemplate.queryForList(sql);
    }

    /**
     * Writes a scheduled export to the specified output path.
     * Returns the absolute path where the file was written.
     */
    public String scheduleExport(String fields, String filter, String outputPath) {
        byte[] data = exportCustomerCsv(fields, filter, null, Integer.MAX_VALUE);

        String targetPath = outputPath != null ? outputPath : "/var/bakery/exports/customers.csv";
        File outputFile = new File(targetPath);

        try (FileWriter writer = new FileWriter(outputFile)) {
            writer.write(new String(data, StandardCharsets.UTF_8));
            log.info("Scheduled export written to: {}", outputFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to write export to {}: {}", targetPath, e.getMessage());
            throw new RuntimeException("Export write failed", e);
        }

        return outputFile.getAbsolutePath();
    }
}
