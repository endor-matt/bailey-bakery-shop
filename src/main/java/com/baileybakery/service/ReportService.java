package com.baileybakery.service;

import org.apache.commons.io.FileUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final JdbcTemplate jdbcTemplate;

    public ReportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> generateSalesReport(String category, String sortBy) {
        String sql = "SELECT r.name, SUM(o.quantity) FROM orders o "
            + "JOIN recipes r ON o.recipe_id = r.id "
            + "WHERE r.category = '" + category + "' "
            + "GROUP BY r.name ORDER BY " + sortBy;
        return jdbcTemplate.queryForList(sql);
    }

    public File generateTempReport(String data) throws IOException {
        File temp = new File("/tmp/report_" + System.currentTimeMillis() + ".csv");
        FileUtils.writeStringToFile(temp, data, StandardCharsets.UTF_8);
        return temp;
    }
}
