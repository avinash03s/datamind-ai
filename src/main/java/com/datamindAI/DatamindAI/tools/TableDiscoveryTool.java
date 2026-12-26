package com.datamindAI.DatamindAI.tools;

import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class TableDiscoveryTool {

    private final JdbcTemplate jdbcTemplate;

    @Schema(name = "discover_database_tables", description = "List tables with their columns and data types.")
    public Map<String, Object> discoverTables(

            @Schema(name = "request", description = "What the user wants to know about tables.")
            String request) {

        try {
            String tables = jdbcTemplate.queryForList("""
                    SELECT table_name,
                           string_agg(column_name || ' ' || data_type, ', ' ORDER BY ordinal_position) AS columns
                    FROM information_schema.columns
                    WHERE table_schema = current_schema()
                    GROUP BY table_name
                    ORDER BY table_name
                    """).toString();

            return Map.of("status", "success", "tables", tables);

        } catch (Exception exception) {
            return Map.of("status", "error", "message", String.valueOf(exception.getMessage()));
        }
    }
}