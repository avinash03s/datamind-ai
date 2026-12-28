
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DynamicDatabaseConnectionService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class TableDiscoveryTool {

    private final DynamicDatabaseConnectionService connectionService;

    @Schema(name = "discover_database_tables", description = """
            Discovers tables, column names and data types
            from the selected user-connected PostgreSQL database and schema.
            
            PURPOSE:
            Helps the AI understand which tables are available
            and what columns each table contains.
            
            USE THIS TOOL WHEN:
            1. The user asks to list available tables.
            2. The user asks which tables exist in a particular schema.
            3. The AI needs table and column information before
               generating a SQL query.
            4. The user wants to explore the structure of a schema.
            
            INFORMATION PROVIDED:
            - Table names.
            - Column names.
            - Column data types.
            - Total number of discovered tables.
            
            DATABASE AND SCHEMA RULES:
            - Always use the actual selected database name.
            - Always provide the target schema name.
            - Use the schema identified from the conversation
              or previous schema discovery results.
            - Never assume or invent database, schema or table names.
            - Never access the protected datamind_app database.
            
            TOOL SELECTION:
            - Use this tool for simple table and column discovery.
            - Use SchemaDiscoveryTool to discover schemas
              and foreign-key relationships.
            - Use DatabaseMetadataTool for detailed metadata
              such as primary keys, foreign keys and constraints.
            - Do not call this tool if the required table information
              is already available in the conversation.
            
            Never invent table names or column information.
            """
    )
    public Map<String, Object> discoverTables(

            @Schema(name = "request", description = """
                    Brief description of what the user wants to discover,
                    such as listing tables or exploring table columns.
                    Use the user's actual request as context.
                    """
            )
            String request,

            @Schema(name = "databaseName", description = """
                    Exact name of the selected user-connected PostgreSQL database.
                    Use the actual database name identified from the conversation
                    or previous database discovery results.
                    Never assume or invent a database name.
                    """
            )
            String databaseName,

            @Schema(name = "schemaName", description = """
                            Exact name of the schema whose tables should be discovered.
                            Use the schema identified from previous conversation
                            or schema discovery results.
                            This parameter is required. Do not leave it empty.
                            """
            )
            String schemaName) {

        try {
            // Validate database name
            if (databaseName == null || databaseName.isBlank()) {
                return Map.of("status", "error", "message", "Database name is required.");
            }

            // Validate schema name
            if (schemaName == null || schemaName.isBlank()) {
                return Map.of("status", "error", "message", "Schema name is required.");
            }

            // Protect application-managed database
            if ("datamind_app".equalsIgnoreCase(databaseName.trim())) {
                return Map.of(
                        "status", "error",
                        "message", "Access denied: datamind_app is a protected system database."
                );
            }

            // Connect to the selected database
            try (Connection connection = connectionService.getConnection(databaseName)) {

                List<Map<String, Object>> tables = fetchTablesWithColumns(schemaName, connection);

                return Map.of(
                        "status", "success",
                        "request", request == null ? "" : request,
                        "database_name", databaseName,
                        "schema_name", schemaName,
                        "total_tables", tables.size(),
                        "tables", tables
                );
            }

        } catch (Exception exception) {
            return Map.of("status", "error", "message", String.valueOf(exception.getMessage()));
        }
    }

    @NotNull
    private static List<Map<String, Object>> fetchTablesWithColumns(String schemaName, Connection connection) {

        JdbcTemplate jdbcTemplate = new JdbcTemplate(new SingleConnectionDataSource(connection, true));

        // Discover tables and their columns
        return jdbcTemplate.queryForList("""
                        SELECT
                            table_name,
                            string_agg(
                                column_name || ' ' || data_type,
                                ', ' ORDER BY ordinal_position
                            ) AS columns
                        FROM information_schema.columns
                        WHERE table_schema = ?
                        GROUP BY table_name
                        ORDER BY table_name
                        """,
                schemaName
        );
    }
}



/*
*    @Schema(name = "discover_database_tables", description = """
            Discovers tables with their column names and data types
            from the selected PostgreSQL database and schema.
            Use this tool when the user asks to explore available tables.
            """)
* */



/*
*               @Schema(name = "request", description = "What the user wants to know about tables.")
            String request,

            @Schema(name = "databaseName", description = "Name of the selected PostgreSQL database.")
            String databaseName,

            @Schema(name = "schemaName", description = "Name of the schema to explore. Use public if appropriate.")
            String schemaName) {
* */