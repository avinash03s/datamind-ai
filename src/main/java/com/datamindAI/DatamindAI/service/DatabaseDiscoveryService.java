package com.datamindAI.DatamindAI.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DatabaseDiscoveryService {
    private final JdbcTemplate jdbcTemplate;

    public DatabaseDiscoveryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> discoverDatabases() {

        String sql = """
                SELECT
                    d.datname AS database_name,
                    pg_get_userbyid(d.datdba) AS owner,
                    pg_encoding_to_char(d.encoding) AS encoding
                FROM pg_database d
                WHERE
                    d.datistemplate = false
                    AND d.datallowconn = true
                    AND has_database_privilege(
                        current_user,
                        d.datname,
                        'CONNECT'
                    )
                ORDER BY d.datname
                """;

        return jdbcTemplate.queryForList(sql);
    }
}
