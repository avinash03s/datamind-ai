package com.datamindAI.DatamindAI.tools;

import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class SchemaDiscoveryTool {

    private final JdbcTemplate jdbcTemplate;

    @Schema(name = "discover_database_schema", description = "List schemas and relationships between tables.")
    public Map<String, Object> discoverSchema(
            @Schema(name = "request", description = "What the user wants to know about schemas.") String request) {

        try {
            String schemas = jdbcTemplate.queryForList("""
                    SELECT schema_name
                    FROM information_schema.schemata
                    WHERE schema_name <> 'information_schema'
                      AND schema_name NOT LIKE 'pg_%'
                    """).toString();

            String relationships = jdbcTemplate.queryForList("""
                    SELECT conrelid::regclass::text AS table_name,
                           pg_get_constraintdef(oid) AS relationship
                    FROM pg_constraint
                    WHERE contype = 'f'
                    """).toString();

            return Map.of("status", "success", "schemas", schemas, "relationships", relationships);

        } catch (Exception exception) {
            return Map.of("status", "error", "message", String.valueOf(exception.getMessage()));
        }
    }
}