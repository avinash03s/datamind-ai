
package com.datamindAI.DatamindAI.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.Statement;

@Service
@RequiredArgsConstructor
public class SqlConfirmationService {

    private final DynamicDatabaseConnectionService connectionService;

    private String pendingSql;
    private String pendingDatabase;
    private String pendingSchema;

    // on the same service instance, preventing simultaneous access to pending SQL data.
    public synchronized void requestConfirmation(String databaseName, String schemaName, String sql) {
        // Store the SQL operation and its target database and schema for later execution
        pendingDatabase = databaseName;
        pendingSchema = schemaName;
        pendingSql = sql;
    }

    // Prevents multiple threads from checking pending confirmation state simultaneously
    public synchronized boolean isConfirmationPending() {
        // Check whether an SQL operation is waiting for user confirmation
        return pendingSql != null;
    }

    public synchronized String confirm() {

        // Stop if there is no SQL operation waiting for confirmation
        if (pendingSql == null) {
            return "No pending SQL operation found.";
        }

        // Copy the pending details into local variables before clearing them
        String sql = pendingSql;
        String database = pendingDatabase;
        String schema = pendingSchema;

        // Clear pending details to prevent the same operation from being confirmed again
        clearPendingQuery();

        /// Protect the application internal chat database.
        if ("datamind_app".equalsIgnoreCase(database.trim())) {
            return "Access denied: datamind_app is a protected system database.";
        }

        try (Connection connection = connectionService.getConnection(database)) {

            if (schema != null && !schema.isBlank()) {

                String safeSchema = schema.replace("\"", "\"\"");

                // Set the selected schema as the search path for subsequent SQL statements.
                try (Statement statement = connection.createStatement()) {
                    statement.execute(
                            "SET search_path TO \"" + safeSchema + "\""
                    );
                }
            }

            // Execute the SQL statement only after the user confirms the operation
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }

            return "SQL operation executed successfully on database: " + database;

        } catch (Exception exception) {
            return "SQL execution failed: " + exception.getMessage();
        }
    }

    public synchronized String cancel() {

        if (pendingSql == null) {
            return "No pending SQL operation found.";
        }

        clearPendingQuery();

        return "SQL operation cancelled successfully.";
    }

    public synchronized void clearPendingQuery() {
        pendingSql = null;
        pendingDatabase = null;
        pendingSchema = null;
    }
}
