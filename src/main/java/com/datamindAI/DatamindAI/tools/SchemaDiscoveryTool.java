
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DynamicDatabaseConnectionService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SchemaDiscoveryTool {

    private final DynamicDatabaseConnectionService connectionService;

    @Schema(name = "discover_database_schema", description = """
                    Discovers schemas and foreign-key relationships
                    in the selected PostgreSQL database.
                    """
    )
    public Map<String, Object> discoverSchema(

            @Schema(name = "databaseName", description = "Name of the target PostgreSQL database.")
            String databaseName,

            @Schema(name = "request", description = "What the user wants to know about schemas.")
            String request) {

        try {

            if (databaseName == null || databaseName.isBlank()) {
                return Map.of(
                        "status", "error",
                        "message", "Database name is required."
                );
            }

            ///Block access to the application's protected chat database.
            if ("datamind_app".equalsIgnoreCase(databaseName.trim())) {
                return Map.of(
                        "status", "error",
                        "message", "Access denied: datamind_app is a protected system database."
                );
            }

            try (Connection connection = connectionService.getConnection(databaseName)) {
                JdbcTemplate jdbcTemplate = new JdbcTemplate(new SingleConnectionDataSource(connection, true));

                String schemas = jdbcTemplate.queryForList("""
                        SELECT schema_name
                        FROM information_schema.schemata
                        WHERE schema_name <> 'information_schema'
                          AND schema_name NOT LIKE 'pg\\_%'
                        ORDER BY schema_name
                        """).toString();

                String relationships = jdbcTemplate.queryForList("""
                        SELECT
                            conrelid::regclass::text AS table_name,
                            pg_get_constraintdef(oid) AS relationship
                        FROM pg_constraint
                        WHERE contype = 'f'
                        """).toString();

                return Map.of(
                        "status", "success",
                        "database_name", databaseName,
                        "schemas", schemas,
                        "relationships", relationships);
            }

        } catch (Exception exception) {
            return Map.of("status", "error", "message", String.valueOf(exception.getMessage()));
        }
    }
}
