
package com.datamindAI.DatamindAI.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Service
public class DynamicDatabaseConnectionService {

    @Value("${spring.datasource.url}")
    private String baseUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    public Connection getConnection(String databaseName)
            throws SQLException {

        if (databaseName == null || databaseName.isBlank()) {
            throw new IllegalArgumentException(
                    "Database name cannot be empty."
            );
        }

        int lastSlash = baseUrl.lastIndexOf('/');

        if (lastSlash == -1) {
            throw new IllegalStateException(
                    "Invalid PostgreSQL datasource URL."
            );
        }

        String databaseUrl =
                baseUrl.substring(0, lastSlash + 1) + databaseName;

        return DriverManager.getConnection(
                databaseUrl,
                username,
                password
        );
    }
}
