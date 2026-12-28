
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DynamicDatabaseConnectionService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// it helps AI understand the database structure before performing database operations.
@Component
@RequiredArgsConstructor
public class DatabaseMetadataTool {

    private final DynamicDatabaseConnectionService connectionService;

    // The agent uses the tools name, description and parameter information to decide when the tool is relevant.
    @Schema(name = "get_database_metadata", description = """
            Retrieves detailed structural metadata from a user-connected database.
            
            PURPOSE:
            Helps the AI understand the database structure, relationships,
            keys and constraints before performing database operations.
            
            USE THIS TOOL WHEN:
            1. The user asks about primary keys or foreign keys.
            2. The user asks about table constraints.
            3. The AI needs to inspect detailed column information.
            4. The AI needs to understand table relationships.
            5. The user requests comprehensive database metadata.
            
            SUPPORTED OPERATIONS:
            - DATABASE: Current database and database user information.
            - SCHEMAS: Available schemas.
            - TABLES: Tables across the selected schema or all schemas.
            - COLUMNS: Column names, data types, nullability and defaults.
            - PRIMARY_KEYS: Primary key columns.
            - FOREIGN_KEYS: Foreign key relationships.
            - CONSTRAINTS: Table constraint information.
            - ALL: Retrieves all supported metadata categories.
            
            DATABASE AND SCHEMA:
            Always provide the actual selected database name.
            Provide a schema name when the request is schema-specific.
            Leave schemaName empty only when metadata from all schemas
            is required.
            
            TOOL SELECTION:
            Use this tool for detailed metadata inspection.
            For simple table discovery, prefer TableDiscoveryTool.
            Do not call this tool unnecessarily when the required
            information is already available in the conversation.
            
            Never invent database metadata or relationships.
            """
    )
    public Map<String, Object> getDatabaseMetadata(
            @Schema(name = "request", description = """
                    Select exactly one metadata operation:
                    DATABASE, SCHEMAS, TABLES, COLUMNS,
                    PRIMARY_KEYS, FOREIGN_KEYS, CONSTRAINTS or ALL.
                    """)
            String request,

            @Schema(name = "databaseName", description = """
                    Exact name of the selected user-connected database.
                    Use the actual database name identified from the conversation
                    or DatabaseTool results.
                    Never use an assumed database name.
                    Never use datamind_app.
                    """)
            String databaseName,

            @Schema(name = "schemaName", description = """
                    Exact schema name to inspect.
                    Use the previously identified schema name.
                    Leave empty when metadata from all schemas is required.
                    """)
            String schemaName) {

        try {

            if (databaseName == null || databaseName.isBlank()) {
                return Map.of(
                        "status", "error",
                        "message", "Database name is required."
                );
            }

            ///Prevent metadata access to the protected application chat database.
            if ("datamind_app".equalsIgnoreCase(databaseName.trim())) {
                return Map.of(
                        "status", "error",
                        "message", "Access denied: datamind_app is a protected system database."
                );
            }

            String operation = request.trim().toUpperCase();

            /// If the user provides a schema name, you store it Otherwise, it remains null.
            /// Why? - Because your metadata queries support two scenarios:
            /// 1) specific schema: retrieve metadata only from that schema.
            /// 2) No schema: retrieve metadata across all schemas covered by the query's filters.
            String schema = null; //Schema handling

            if (schemaName != null && !schemaName.isBlank()) {
                schema = schemaName.trim();
            }

            /// Establishing the database connection
            try (Connection connection = connectionService.getConnection(databaseName)) {
                JdbcTemplate jdbcTemplate = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
                Map<String, Object> result = new HashMap<>();

                /// Instead of creating 8 separate methods as tools, you handle 8 metadata operations through one tool method.
                switch (operation) {

                    //Retrieve information about the currently connected database.
                    case "DATABASE" -> {
                        result.put("database", jdbcTemplate.queryForMap("""
                                SELECT
                                    current_database() AS database_name,
                                    current_user AS database_user
                                """));
                    }

                    //Retrieve available schemas from the connected database.
                    case "SCHEMAS" -> {
                        result.put("schemas", jdbcTemplate.queryForList("""
                                SELECT schema_name
                                FROM information_schema.schemata
                                WHERE schema_name NOT IN ('information_schema')
                                  AND schema_name NOT LIKE 'pg\\_%'
                                ORDER BY schema_name
                                """));
                    }

                    //Retrieve tables from the selected schema or across the filtered schemas.
                    case "TABLES" -> {
                        result.put("tables", getTables(jdbcTemplate, schema));
                    }

                    //Retrieve column information from database tables.
                    case "COLUMNS" -> {
                        result.put("columns", getColumns(jdbcTemplate, schema));
                    }

                    //Retrieve primary key information.
                    case "PRIMARY_KEYS" -> {
                        result.put("primary_keys",
                                getPrimaryKeys(jdbcTemplate, schema));
                    }

                    case "FOREIGN_KEYS" -> {
                        result.put("foreign_keys",
                                getForeignKeys(jdbcTemplate, schema));
                    }

                    case "CONSTRAINTS" -> {
                        result.put("constraints",
                                getConstraints(jdbcTemplate, schema));
                    }

                    case "ALL" -> {
                        result.put("database", jdbcTemplate.queryForMap("""
                                SELECT
                                    current_database() AS database_name,
                                    current_user AS database_user
                                """));

                        result.put("schemas", jdbcTemplate.queryForList("""
                                SELECT schema_name
                                FROM information_schema.schemata
                                WHERE schema_name NOT IN ('information_schema')
                                  AND schema_name NOT LIKE 'pg\\_%'
                                ORDER BY schema_name
                                """));

                        result.put("tables", getTables(jdbcTemplate, schema));
                        result.put("columns", getColumns(jdbcTemplate, schema));
                        result.put("primary_keys", getPrimaryKeys(jdbcTemplate, schema));
                        result.put("foreign_keys", getForeignKeys(jdbcTemplate, schema));
                        result.put("constraints", getConstraints(jdbcTemplate, schema));
                    }

                    default -> {
                        return Map.of(
                                "status", "error",
                                "message", "Unsupported metadata request.",
                                "supported_operations", List.of(
                                        "DATABASE", "SCHEMAS", "TABLES",
                                        "COLUMNS", "PRIMARY_KEYS",
                                        "FOREIGN_KEYS", "CONSTRAINTS", "ALL"
                                )
                        );
                    }
                }

                result.put("status", "success");
                result.put("database_name", databaseName);
                result.put("schema_name", schema == null ? "ALL_SCHEMAS" : schema);
                result.put("requested_metadata", operation);

                return result;
            }

        } catch (Exception exception) {

            return Map.of(
                    "status", "error",
                    "message", "Unable to retrieve database metadata.",
                    "error", exception.getMessage());
        }
    }

// The database structure is dynamic. So, you need a structure that can store unknown column names and their values.
    private List<Map<String, Object>> getTables(
            JdbcTemplate jdbc,
            String schema) {

        return jdbc.queryForList("""
                SELECT table_schema, table_name, table_type
                FROM information_schema.tables
                WHERE (?::text IS NULL OR table_schema = ?)
                  AND table_schema NOT IN ('information_schema')
                  AND table_schema NOT LIKE 'pg\\_%'
                ORDER BY table_schema, table_name
                """, schema, schema);
    }

    private List<Map<String, Object>> getColumns(JdbcTemplate jdbc, String schema) {

        return jdbc.queryForList("""
                SELECT table_schema, table_name, column_name,
                       data_type, is_nullable, column_default
                FROM information_schema.columns
                WHERE (?::text IS NULL OR table_schema = ?)
                  AND table_schema NOT IN ('information_schema')
                  AND table_schema NOT LIKE 'pg\\_%'
                ORDER BY table_schema, table_name, ordinal_position
                """, schema, schema);
    }

    private List<Map<String, Object>> getPrimaryKeys(JdbcTemplate jdbc, String schema) {

        return jdbc.queryForList("""
                SELECT
                    tc.table_schema,
                    tc.table_name,
                    kcu.column_name
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu
                  ON tc.constraint_name = kcu.constraint_name
                 AND tc.table_schema = kcu.table_schema
                WHERE tc.constraint_type = 'PRIMARY KEY'
                  AND (?::text IS NULL OR tc.table_schema = ?)
                ORDER BY tc.table_schema, tc.table_name,
                         kcu.ordinal_position
                """, schema, schema);
    }

    private List<Map<String, Object>> getForeignKeys(JdbcTemplate jdbc, String schema) {

        return jdbc.queryForList("""
                SELECT
                    tc.table_schema,
                    tc.table_name,
                    kcu.column_name,
                    ccu.table_schema AS referenced_schema,
                    ccu.table_name AS referenced_table,
                    ccu.column_name AS referenced_column
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu
                  ON tc.constraint_name = kcu.constraint_name
                 AND tc.table_schema = kcu.table_schema
                JOIN information_schema.constraint_column_usage ccu
                  ON ccu.constraint_name = tc.constraint_name
                 AND ccu.constraint_schema = tc.constraint_schema
                WHERE tc.constraint_type = 'FOREIGN KEY'
                  AND (?::text IS NULL OR tc.table_schema = ?)
                ORDER BY tc.table_schema, tc.table_name
                """, schema, schema);
    }

    private List<Map<String, Object>> getConstraints(JdbcTemplate jdbc, String schema) {

        return jdbc.queryForList("""
                SELECT
                    constraint_schema,
                    constraint_name,
                    table_name,
                    constraint_type
                FROM information_schema.table_constraints
                WHERE (?::text IS NULL OR constraint_schema = ?)
                  AND constraint_schema NOT IN ('information_schema')
                  AND constraint_schema NOT LIKE 'pg\\_%'
                ORDER BY constraint_schema, table_name, constraint_type
                """, schema, schema);
    }
}


/*
*  @Schema(name = "get_database_metadata", description = """
                    Retrieves PostgreSQL metadata from a selected database.
                    Supports database details, schemas, tables, columns,
                    primary keys, foreign keys, constraints and all metadata.
                    If schemaName is empty, retrieves metadata from all schemas.
                    """)

               @Schema(name = "request", description = """
                            DATABASE, SCHEMAS, TABLES, COLUMNS,
                            PRIMARY_KEYS, FOREIGN_KEYS, CONSTRAINTS or ALL.
                            """)
            String request,

            @Schema(name = "databaseName", description = "Name of the target PostgreSQL database.")
            String databaseName,

            @Schema(name = "schemaName", description = "Target schema name. Leave empty for all schemas.")
            String schemaName) {

                    * */