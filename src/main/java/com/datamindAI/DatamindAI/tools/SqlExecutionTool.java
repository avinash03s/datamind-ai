
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DynamicDatabaseConnectionService;
import com.datamindAI.DatamindAI.service.SqlConfirmationService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SqlExecutionTool {

    private final DynamicDatabaseConnectionService connectionService;
    private final SqlConfirmationService confirmationService;

    @Schema(name = "executeQuery", description = """
                    Executes one SQL statement on the selected PostgreSQL database
                    and schema. UPDATE, DELETE, ALTER, DROP, TRUNCATE,
                    CREATE OR REPLACE and INSERT ON CONFLICT DO UPDATE
                    require user confirmation.
                    """
    )
    public String executeQuery(

            @Schema(name = "sql", description = "Complete SQL query to execute.")
            String sql,

            @Schema(name = "databaseName", description = "Target PostgreSQL database name.")
            String databaseName,

            @Schema(name = "schemaName", description = "Target schema name. Use public if appropriate.")
            String schemaName) {

        try {

            if (sql == null || sql.isBlank()) {
                return "Error: SQL query cannot be empty.";
            }

            if (databaseName == null || databaseName.isBlank()) {
                return "Error: Database name is required.";
            }

            /// Prevent the AI agent from modifying the application's chat database.
            if ("datamind_app".equalsIgnoreCase(databaseName.trim())) {
                return "Access denied: datamind_app is a protected system database.";
            }

            String query = sql.trim();

            if (query.endsWith(";")) {
                query = query.substring(0, query.length() - 1).trim();
            }

            if (query.contains(";")) {
                return "Error: Only one SQL query is allowed.";
            }

            String upper = query.toUpperCase()
                    .replaceAll("\\s+", " ");

            String operation = upper.split(" ")[0];

            boolean needsConfirmation = List.of("UPDATE", "DELETE", "ALTER", "DROP", "TRUNCATE").contains(operation) || upper.startsWith("CREATE OR REPLACE") || (operation.equals("INSERT") && upper.contains("DO UPDATE"));

            if (needsConfirmation) {

                if (confirmationService.isConfirmationPending()) {
                    return "Error: Another operation is already waiting for confirmation.";
                }

                confirmationService.requestConfirmation(databaseName, schemaName, query);

                return "CONFIRMATION_REQUIRED: " + query;
            }

            try (Connection connection = connectionService.getConnection(databaseName)) {

                setSchema(connection, schemaName);

                JdbcTemplate jdbcTemplate = new JdbcTemplate(new SingleConnectionDataSource(connection, true));

                return switch (operation) {

                    case "SELECT" ->
                            jdbcTemplate.queryForList(query)
                                    .stream()
                                    .limit(50)
                                    .toList()
                                    .toString();

                    case "INSERT" ->
                            "INSERT successful. Affected rows: " + jdbcTemplate.update(query);

                    case "CREATE" -> {
                        jdbcTemplate.execute(query);
                        yield "CREATE executed successfully.";
                    }

                    default -> "Error: Unsupported SQL operation.";
                };
            }

        } catch (Exception exception) {
            return "SQL execution failed: " + exception.getMessage();
        }
    }

    private void setSchema(Connection connection, String schemaName)
            throws Exception {

        if (schemaName == null || schemaName.isBlank()) {
            return;
        }

        String safeSchema = schemaName.replace("\"", "\"\"");

        try (var statement = connection.createStatement()) {
            statement.execute("SET search_path TO \"" + safeSchema + "\"");
        }
    }
}