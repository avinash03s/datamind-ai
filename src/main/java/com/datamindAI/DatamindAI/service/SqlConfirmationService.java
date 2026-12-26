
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

    public synchronized void requestConfirmation(String databaseName, String schemaName, String sql) {
        pendingDatabase = databaseName;
        pendingSchema = schemaName;
        pendingSql = sql;
    }

    public synchronized boolean isConfirmationPending() {
        return pendingSql != null;
    }

    public synchronized String confirm() {

        if (pendingSql == null) {
            return "No pending SQL operation found.";
        }

        String sql = pendingSql;
        String database = pendingDatabase;
        String schema = pendingSchema;

        clearPendingQuery();

        /// Protect the application internal chat database.
        if ("datamind_app".equalsIgnoreCase(database.trim())) {
            return "Access denied: datamind_app is a protected system database.";
        }

        try (Connection connection =
                     connectionService.getConnection(database)) {

            if (schema != null && !schema.isBlank()) {

                String safeSchema = schema.replace("\"", "\"\"");

                try (Statement statement = connection.createStatement()) {
                    statement.execute(
                            "SET search_path TO \"" + safeSchema + "\""
                    );
                }
            }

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
