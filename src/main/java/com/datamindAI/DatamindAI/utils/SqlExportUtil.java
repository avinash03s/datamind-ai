package com.datamindAI.DatamindAI.utils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SqlExportUtil {

    public static byte[] generateSql(
            String tableName,
            List<Map<String, Object>> records) {

        validateIdentifier(tableName);

        StringBuilder sql = new StringBuilder();

        sql.append("-- DataMind AI SQL Export\n");
        sql.append("-- Table: ").append(tableName).append("\n\n");

        if (records == null || records.isEmpty()) {
            sql.append("-- No records found.\n");
            return sql.toString().getBytes(StandardCharsets.UTF_8);
        }

        List<String> columns =
                records.get(0).keySet().stream().toList();

        for (Map<String, Object> record : records) {

            sql.append("INSERT INTO ")
                    .append(quoteIdentifier(tableName))
                    .append(" (");

            sql.append(
                    columns.stream()
                            .map(SqlExportUtil::quoteIdentifier)
                            .collect(Collectors.joining(", "))
            );

            sql.append(") VALUES (");

            sql.append(
                    columns.stream()
                            .map(column -> formatValue(record.get(column)))
                            .collect(Collectors.joining(", "))
            );

            sql.append(");\n");
        }

        return sql.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String formatValue(Object value) {

        if (value == null) {
            return "NULL";
        }

        if (value instanceof Number ||
                value instanceof Boolean) {
            return value.toString();
        }

        if (value instanceof byte[]) {
            throw new IllegalArgumentException(
                    "Binary values are not supported in SQL export."
            );
        }

        String escaped = value.toString()
                .replace("'", "''");

        return "'" + escaped + "'";
    }

    private static void validateIdentifier(String identifier) {

        if (identifier == null ||
                !identifier.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException(
                    "Invalid SQL table or column identifier."
            );
        }
    }

    private static String quoteIdentifier(String identifier) {

        validateIdentifier(identifier);

        return "\"" + identifier + "\"";
    }
}
