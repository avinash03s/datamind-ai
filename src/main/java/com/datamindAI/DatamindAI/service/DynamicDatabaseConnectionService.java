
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

        // Validate the database name before creating the connection.
        if (databaseName == null || databaseName.isBlank()) {
            throw new IllegalArgumentException("Database name cannot be empty.");
        }

        // Find the last '/' in the datasource URL to separate the database name.
        int lastSlash = baseUrl.lastIndexOf('/');

        // Stop execution if the configured datasource URL is invalid.
        if (lastSlash == -1) {
            throw new IllegalStateException("Invalid PostgreSQL datasource URL.");
        }

        // Replace the default database name with the requested database name.
        String databaseUrl = baseUrl.substring(0, lastSlash + 1) + databaseName;

        // Establish a JDBC connection
        return DriverManager.getConnection(databaseUrl, username, password);
    }
}
