package com.datamindAI.DatamindAI.tools;

import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class CreateDatabaseTool {

    private final JdbcTemplate jdbcTemplate;

    // The name must start with a letter or underscore and contain at most 63 characters
    private static final Pattern DATABASE_NAME_PATTERN = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]{0,62}");

    @Schema(description = """
            Creates a new PostgreSQL database.
            Use this tool only when the user explicitly asks to create a new database.
            The connection is made through the configured postgres maintenance database.
            This tool does not create PostgreSQL users or roles.
            """)
    public String createDatabase(@Schema(description = "Name of the new database to create.")String databaseName) {

        if (databaseName == null || databaseName.isBlank()) {
            return "Database name cannot be empty.";
        }

        databaseName = databaseName.trim();

        if (!DATABASE_NAME_PATTERN.matcher(databaseName).matches()) {
            return "Invalid database name. Use only letters, numbers and underscores, and start with a letter or underscore.";
        }

        if (databaseName.equalsIgnoreCase("datamind_app")) {
            return "The datamind_app database is protected and cannot be created or modified through this tool.";
        }

        try {
            // Check PostgreSQL system catalog to see whether this database already exists.
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_database WHERE datname = ?",
                    Integer.class,
                    databaseName
            );

            // Stop execution if a database with the same name already exists
            if (count != null && count > 0) {
                return "Database '" + databaseName + "' already exists.";
            }

            // PostgresSQL requires the database name to be an SQL identifier.
            // The name is validated above and quoted before execution.
            jdbcTemplate.execute("CREATE DATABASE \"" + databaseName + "\"");

            return "Database '" + databaseName + "' created successfully.";

        } catch (Exception e) {
            return "Could not create database '" + databaseName + "'. Reason: " + e.getMessage();
        }
    }
}