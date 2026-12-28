
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DynamicDatabaseConnectionService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.Map;

/**
 * SchemaDiscoveryTool helps the AI understand the database structure.
 * It discovers available schemas and identifies foreign-key relationships between tables.
 * This allows the agent to understand how different tables are connected before generating database queries
 */
@Component
@RequiredArgsConstructor
public class SchemaDiscoveryTool {

    private final DynamicDatabaseConnectionService connectionService;

    @Schema(name = "discoverSchema", description = """
            Discovers available schemas and foreign-key relationships
            in the selected user-connected PostgreSQL database.
            
            PURPOSE:
            Helps the AI understand the database structure and how
            tables are connected through foreign-key relationships.
            
            USE THIS TOOL WHEN:
            1. The user asks to list or explore database schemas.
            2. The AI needs to identify foreign-key relationships.
            3. The AI needs to understand how tables are connected
               before generating a query involving multiple tables.
            
            INFORMATION PROVIDED:
            - Available schemas in the selected database.
            - Foreign-key relationships between tables.
            - Table names and their foreign-key constraint definitions.
            
            DATABASE RULES:
            - Always use the actual selected database name.
            - Never assume or invent a database name.
            - Never access the protected datamind_app database.
            
            TOOL SELECTION:
            - Use this tool for schema discovery and relationship inspection.
            - Use TableDiscoveryTool for simple table and column discovery.
            - Use DatabaseMetadataTool for detailed metadata such as
              primary keys, columns, constraints and foreign keys.
            - Do not call this tool when the required information
              is already available in the conversation.
            
            Never invent schemas or foreign-key relationships.
            """
    )
    public Map<String, Object> discoverSchema(

            @Schema(name = "databaseName", description = """
                    Exact name of the selected user-connected PostgreSQL database.
                    Use the actual database name identified from the conversation
                    or previous database discovery results.
                    Never use an assumed or incomplete database name.
                    """
            )
            String databaseName,

            @Schema(
                    name = "request",
                    description = """
                            Brief description of what the user wants to discover,
                            such as available schemas or foreign-key relationships.
                            Use the user's actual request as context.
                            """
            )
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


/*
*    @Schema(name = "discover_database_schema", description = """
                    Discovers schemas and foreign-key relationships
                    in the selected PostgreSQL database.
                    """
    )
* */

/*
*       @Schema(name = "databaseName", description = "Name of the target PostgreSQL database.")
            String databaseName,

            @Schema(name = "request", description = "What the user wants to know about schemas.")
            String request) {
* */