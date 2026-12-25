package com.datamindAI.DatamindAI.service;

import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DatabaseBrowserService {

    private final DataSource dataSource;
    private final Environment environment;

    public DatabaseBrowserService(
            DataSource dataSource,
            Environment environment) {
        this.dataSource = dataSource;
        this.environment = environment;
    }

    // Get a connection to the selected database.
    private Connection getDatabaseConnection(String databaseName)
            throws SQLException {

        if (databaseName == null ||
                !databaseName.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Invalid database name");
        }

        // Verify that the database exists and is accessible.
        try (Connection currentConnection = dataSource.getConnection();
             PreparedStatement statement =
                     currentConnection.prepareStatement(
                             "SELECT 1 FROM pg_database WHERE datname = ?")) {

            statement.setString(1, databaseName);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException(
                            "Database not found: " + databaseName);
                }
            }
        }

        String baseUrl = environment.getRequiredProperty(
                "spring.datasource.url");

        String username = environment.getRequiredProperty(
                "spring.datasource.username");

        String password = environment.getProperty(
                "spring.datasource.password", "");

        int queryIndex = baseUrl.indexOf('?');

        String query = queryIndex >= 0
                ? baseUrl.substring(queryIndex)
                : "";

        String urlWithoutQuery = queryIndex >= 0
                ? baseUrl.substring(0, queryIndex)
                : baseUrl;

        int lastSlash = urlWithoutQuery.lastIndexOf('/');

        if (lastSlash < 0) {
            throw new IllegalStateException(
                    "Invalid PostgreSQL datasource URL");
        }

        String selectedDatabaseUrl =
                urlWithoutQuery.substring(0, lastSlash + 1)
                        + databaseName
                        + query;

        return DriverManager.getConnection(
                selectedDatabaseUrl,
                username,
                password);
    }

    // Get all tables from the public schema.
    public List<Map<String, Object>> getTables(String databaseName) {

        List<Map<String, Object>> tables = new ArrayList<>();

        try (Connection connection =
                     getDatabaseConnection(databaseName);
             PreparedStatement statement =
                     connection.prepareStatement("""
                         SELECT table_name, table_type
                         FROM information_schema.tables
                         WHERE table_schema = 'public'
                         ORDER BY table_name
                         """);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Map<String, Object> table = new LinkedHashMap<>();

                table.put("tableName",
                        resultSet.getString("table_name"));

                table.put("tableType",
                        resultSet.getString("table_type"));

                tables.add(table);
            }

            return tables;

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Unable to fetch tables: " + exception.getMessage(),
                    exception);
        }
    }

    // Get table columns, types and primary key information.
    public List<Map<String, Object>> getColumns(
            String databaseName,
            String tableName) {

        validateTableName(tableName);

        List<Map<String, Object>> columns = new ArrayList<>();

        try (Connection connection =
                     getDatabaseConnection(databaseName)) {

            DatabaseMetaData metadata = connection.getMetaData();

            try (ResultSet primaryKeys =
                         metadata.getPrimaryKeys(
                                 null, "public", tableName)) {

                List<String> primaryKeyNames = new ArrayList<>();

                while (primaryKeys.next()) {
                    primaryKeyNames.add(
                            primaryKeys.getString("COLUMN_NAME"));
                }

                try (ResultSet resultSet =
                             metadata.getColumns(
                                     null, "public", tableName, null)) {

                    while (resultSet.next()) {

                        Map<String, Object> column =
                                new LinkedHashMap<>();

                        String columnName =
                                resultSet.getString("COLUMN_NAME");

                        column.put("name", columnName);
                        column.put("type",
                                resultSet.getString("TYPE_NAME"));
                        column.put("size",
                                resultSet.getInt("COLUMN_SIZE"));
                        column.put("nullable",
                                resultSet.getInt("NULLABLE") ==
                                        DatabaseMetaData.columnNullable);
                        column.put("primaryKey",
                                primaryKeyNames.contains(columnName));

                        columns.add(column);
                    }
                }
            }

            if (columns.isEmpty()) {
                throw new IllegalArgumentException(
                        "Table not found: " + tableName);
            }

            return columns;

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Unable to fetch columns: " + exception.getMessage(),
                    exception);
        }
    }

    // Get table records with pagination.
    public Map<String, Object> getTableData(
            String databaseName,
            String tableName,
            int page,
            int size) {

        validateTableName(tableName);

        if (page < 0 || size < 1 || size > 200) {
            throw new IllegalArgumentException(
                    "Invalid page or page size");
        }

        List<Map<String, Object>> columns =
                getColumns(databaseName, tableName);

        List<Map<String, Object>> rows = new ArrayList<>();

        String quote;

        try (Connection connection =
                     getDatabaseConnection(databaseName)) {

            DatabaseMetaData metadata = connection.getMetaData();

            quote = metadata.getIdentifierQuoteString().trim();

            if (quote.isEmpty()) {
                quote = "\"";
            }

            String quotedTable =
                    quote + tableName.replace(quote, quote + quote) + quote;

            int offset = page * size;

            String sql = "SELECT * FROM " + quote + "public" + quote
                    + "." + quotedTable
                    + " LIMIT ? OFFSET ?";

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, size);
                statement.setInt(2, offset);

                try (ResultSet resultSet = statement.executeQuery()) {

                    ResultSetMetaData resultMetadata =
                            resultSet.getMetaData();

                    int columnCount =
                            resultMetadata.getColumnCount();

                    while (resultSet.next()) {

                        Map<String, Object> row =
                                new LinkedHashMap<>();

                        for (int i = 1; i <= columnCount; i++) {

                            row.put(
                                    resultMetadata.getColumnLabel(i),
                                    resultSet.getObject(i)
                            );
                        }

                        rows.add(row);
                    }
                }
            }

            String countSql = "SELECT COUNT(*) FROM "
                    + quote + "public" + quote
                    + "." + quotedTable;

            long totalRows;

            try (PreparedStatement countStatement =
                         connection.prepareStatement(countSql);
                 ResultSet countResult = countStatement.executeQuery()) {

                countResult.next();
                totalRows = countResult.getLong(1);
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("database", databaseName);
            response.put("table", tableName);
            response.put("columns", columns);
            response.put("rows", rows);
            response.put("page", page);
            response.put("size", size);
            response.put("totalRows", totalRows);

            return response;

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Unable to fetch table data: "
                            + exception.getMessage(),
                    exception);
        }
    }

    private void validateTableName(String tableName) {

        if (tableName == null ||
                !tableName.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Invalid table name");
        }
    }
}
