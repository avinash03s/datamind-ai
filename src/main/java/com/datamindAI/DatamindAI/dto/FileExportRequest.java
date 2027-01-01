package com.datamindAI.DatamindAI.dto;

public class FileExportRequest {

    private String format;
    private String sourceType;
    private String databaseName;
    private String tableName;
    private String sqlQuery;

    public FileExportRequest() {
    }

    public FileExportRequest(
            String format,
            String sourceType,
            String databaseName,
            String tableName,
            String sqlQuery) {
        this.format = format;
        this.sourceType = sourceType;
        this.databaseName = databaseName;
        this.tableName = tableName;
        this.sqlQuery = sqlQuery;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getSqlQuery() {
        return sqlQuery;
    }

    public void setSqlQuery(String sqlQuery) {
        this.sqlQuery = sqlQuery;
    }
}
