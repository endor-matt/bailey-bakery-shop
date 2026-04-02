package com.baileybakery.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Service
public class DatabaseConfigService {

    @Value("${spring.datasource.url}")
    private String defaultJdbcUrl;

    public Connection getConnection(String jdbcUrl) throws SQLException {
        String url = (jdbcUrl != null && !jdbcUrl.isEmpty()) ? jdbcUrl : defaultJdbcUrl;
        return DriverManager.getConnection(url);
    }

    public Connection getDefaultConnection() throws SQLException {
        return DriverManager.getConnection(defaultJdbcUrl);
    }
}
