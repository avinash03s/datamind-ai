package com.datamindAI.DatamindAI.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class DatabaseConnectionController {
    private final JdbcTemplate jdbcTemplate;

    public DatabaseConnectionController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/database/connection")
    public Map<String, Object> testConnection() {

        return jdbcTemplate.queryForMap("""
                SELECT
                    current_database() AS database_name,
                    current_user AS username,
                    version() AS postgres_version
                """);
    }
}
