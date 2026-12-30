
package com.datamindAI.DatamindAI.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class SqlConfirmationService {

    private final DynamicDatabaseConnectionService connectionService;

    // Each chat session keeps its own pending SQL operation.
    private final ConcurrentHashMap<String, PendingSqlOperation> pendingOperations = new ConcurrentHashMap<>();

    private record PendingSqlOperation(String databaseName, String schemaName, String sql) {
    }

    public boolean requestConfirmation(String sessionId, String databaseName, String schemaName, String sql) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("Session ID is required.");
        }

        PendingSqlOperation operation = new PendingSqlOperation(databaseName, schemaName, sql);

        // Prevent replacing an operation that is already waiting for confirmation.
        boolean added = pendingOperations.putIfAbsent(sessionId, operation) == null;

        if (added) {
            log.info("SQL confirmation requested for session: {}", sessionId);
        } else {
            log.warn("A SQL operation is already pending for session: {}", sessionId);
        }

        return added;
    }

    public boolean isConfirmationPending(String sessionId) {
        return sessionId != null && pendingOperations.containsKey(sessionId);
    }

    public String confirm(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return "Session ID is required.";
        }

        // Remove only this session's operation to prevent duplicate execution.
        PendingSqlOperation operation = pendingOperations.remove(sessionId);

        if (operation == null) {
            return "No pending SQL operation found for this chat.";
        }

        String databaseName = operation.databaseName();

        // Never allow changes to the application's internal chat database.
        if ("datamind_app".equalsIgnoreCase(databaseName)) {
            log.warn("Blocked protected database operation for session: {}", sessionId);
            return "Operation denied. The internal application database is protected.";
        }

        try (Connection connection = connectionService.getConnection(databaseName)) {

            if (operation.schemaName() != null && !operation.schemaName().isBlank()) {

                // Escape quotes before setting the schema.
                String safeSchema = operation.schemaName().replace("\"", "\"\"");

                try (Statement schemaStatement = connection.createStatement()) {
                    schemaStatement.execute(
                            "SET search_path TO \"" + safeSchema + "\""
                    );
                }
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute(operation.sql());
            }

            log.info("Confirmed SQL operation executed for session: {}", sessionId);

            return "SQL operation executed successfully.";

        } catch (Exception exception) {
            log.error("SQL confirmation execution failed for session: {}", sessionId, exception);
            return "SQL execution failed: " + exception.getMessage();
        }
    }

    public String cancel(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return "Session ID is required.";
        }
        PendingSqlOperation removed = pendingOperations.remove(sessionId);

        if (removed == null) {
            return "No pending SQL operation found for this chat.";
        }

        log.info("Pending SQL operation cancelled for session: {}", sessionId);

        return "SQL operation cancelled successfully.";
    }
}
