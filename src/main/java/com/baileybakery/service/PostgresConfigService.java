package com.baileybakery.service;

import org.springframework.stereotype.Service;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Service
public class PostgresConfigService {

    public Connection getProductionConnection(String host, String port,
                                               String dbName, String properties) throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL driver not found", e);
        }
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + dbName + "?" + properties;
        return DriverManager.getConnection(url);
    }
}
