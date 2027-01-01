
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.FileExportRequest;
import com.datamindAI.DatamindAI.utils.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class FileExportService {

    private final DynamicDatabaseConnectionService connectionService;

    private static final Pattern IDENTIFIER =
            Pattern.compile("[a-zA-Z0-9_]+");

    public FileExportService(
            DynamicDatabaseConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    public byte[] exportFile(FileExportRequest request)
            throws IOException {

        String format = validateExportRequest(request);

        String databaseName = request.getDatabaseName();

        if ("datamind_app".equalsIgnoreCase(databaseName.trim())) {
            throw new IllegalArgumentException(
                    "Access denied: datamind_app is protected.");
        }

        List<Map<String, Object>> records =
                retrieveRecords(request);

        return generateFile(request, records);
    }

    public List<Map<String, Object>> retrieveRecords(
            FileExportRequest request) {

        String databaseName = request.getDatabaseName().trim();

        if ("datamind_app".equalsIgnoreCase(databaseName)) {
            throw new IllegalArgumentException(
                    "Access denied: datamind_app is protected.");
        }

        try (Connection connection =
                     connectionService.getConnection(databaseName)) {

            JdbcTemplate jdbcTemplate =
                    new JdbcTemplate(
                            new SingleConnectionDataSource(connection, true));

            String sourceType =
                    request.getSourceType().trim().toUpperCase();

            if ("TABLE_DATA".equals(sourceType)) {

                String tableName = request.getTableName().trim();

                validateIdentifier(tableName);

                String sql = "SELECT * FROM public.\""
                        + tableName + "\"";

                return jdbcTemplate.queryForList(sql);
            }

            String sql = validateSelectQuery(request.getSqlQuery());

            return jdbcTemplate.queryForList(sql);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to retrieve export data: "
                            + exception.getMessage(),
                    exception);
        }
    }

    public byte[] generateFile(
            FileExportRequest request,
            List<Map<String, Object>> records) throws IOException {

        String format = validateExportRequest(request);

        return switch (format) {

            case "XLSX" -> ExcelExportUtil.generateExcel(records);

            case "CSV" -> CsvExportUtil.generateCsv(records);

            case "PDF" -> PdfExportUtil.generatePdf(records);

            case "TXT" -> TextExportUtil.generateTxt(records);

            case "SQL" -> {
                validateIdentifier(request.getTableName());

                yield SqlExportUtil.generateSql(
                        request.getTableName(),
                        records);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported export format.");
        };
    }

    public String validateExportRequest(FileExportRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Export request cannot be empty.");
        }

        if (request.getFormat() == null ||
                request.getFormat().isBlank()) {
            throw new IllegalArgumentException(
                    "Please specify a file format.");
        }

        String format = request.getFormat().trim().toUpperCase();

        if (!List.of("XLSX", "CSV", "PDF", "TXT", "SQL")
                .contains(format)) {
            throw new IllegalArgumentException(
                    "Unsupported file format: " + format);
        }

        if (request.getDatabaseName() == null ||
                request.getDatabaseName().isBlank()) {
            throw new IllegalArgumentException(
                    "Database name is required.");
        }

        if (request.getSourceType() == null ||
                request.getSourceType().isBlank()) {
            throw new IllegalArgumentException(
                    "Please specify the export data source.");
        }

        String sourceType =
                request.getSourceType().trim().toUpperCase();

        if (!List.of("TABLE_DATA", "QUERY_RESULT")
                .contains(sourceType)) {
            throw new IllegalArgumentException(
                    "Invalid export source type.");
        }

        if ("TABLE_DATA".equals(sourceType) &&
                (request.getTableName() == null ||
                        request.getTableName().isBlank())) {
            throw new IllegalArgumentException(
                    "Table name is required.");
        }

        if ("QUERY_RESULT".equals(sourceType) &&
                (request.getSqlQuery() == null ||
                        request.getSqlQuery().isBlank())) {
            throw new IllegalArgumentException(
                    "SQL query is required.");
        }

        return format;
    }

    private String validateSelectQuery(String sql) {

        String query = sql.trim();

        if (query.endsWith(";")) {
            query = query.substring(0, query.length() - 1).trim();
        }

        if (query.contains(";")) {
            throw new IllegalArgumentException(
                    "Only one SQL statement is allowed.");
        }

        String normalized = query.toUpperCase()
                .replaceAll("\\s+", " ");

        if (!normalized.startsWith("SELECT ")) {
            throw new IllegalArgumentException(
                    "Only SELECT queries are allowed for export.");
        }

        if (normalized.matches("(?s).*\\b(INTO|FOR UPDATE|FOR SHARE)\\b.*")) {
            throw new IllegalArgumentException(
                    "This SELECT query contains a restricted clause.");
        }

        return query;
    }

    private void validateIdentifier(String value) {

        if (value == null ||
                !IDENTIFIER.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Invalid table name.");
        }
    }
}
