
package com.datamindAI.DatamindAI.service;

import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.Statement;

@Service
public class SqlConfirmationService {

    private final DynamicDatabaseConnectionService connectionService;

    private String pendingSql;
    private String pendingDatabase;
    private String pendingSchema;

    public SqlConfirmationService(
            DynamicDatabaseConnectionService connectionService) {

        this.connectionService = connectionService;
    }

    public synchronized void requestConfirmation(
            String databaseName,
            String schemaName,
            String sql) {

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

            return "SQL operation executed successfully on database: "
                    + database;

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



//
//package com.datamindAI.DatamindAI.service;
//
//import lombok.RequiredArgsConstructor;
//import org.springframework.jdbc.core.JdbcTemplate;
//import org.springframework.stereotype.Service;
//
//@Service
//@RequiredArgsConstructor
//public class SqlConfirmationService {
//
//    private final JdbcTemplate jdbcTemplate;
//    private String pendingSql;
//
//    // Store SQL and wait for user's confirmation
//    public synchronized void requestConfirmation(String sql) {
//        pendingSql = sql;
//    }
//
//    // Check whether confirmation is pending
//    public synchronized boolean isConfirmationPending() {
//        return pendingSql != null;
//    }
//
//    // Execute SQL after user clicks Confirm
//    public synchronized String confirm() {
//
//        if (pendingSql == null) {
//            return "No pending SQL operation found.";
//        }
//
//        String sql = pendingSql;
//        pendingSql = null;
//
//        try {
//            jdbcTemplate.execute(sql);
//            return "SQL operation executed successfully.";
//
//        } catch (Exception exception) {
//            return "SQL execution failed: " + exception.getMessage();
//        }
//    }
//
//    // Discard SQL after user clicks Cancel
//    public synchronized String cancel() {
//        if (pendingSql == null) {
//            return "No pending SQL operation found.";
//        }
//        pendingSql = null;
//        return "SQL operation cancelled successfully.";
//    }
//
//    // Clear any previous pending operation when a new chat starts
//    public synchronized void clearPendingQuery() {
//        pendingSql = null;
//    }
//}
