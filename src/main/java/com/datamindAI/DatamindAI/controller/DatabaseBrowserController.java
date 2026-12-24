package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.service.DatabaseBrowserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/database-browser")
public class DatabaseBrowserController {

    private final DatabaseBrowserService databaseBrowserService;

    public DatabaseBrowserController(
            DatabaseBrowserService databaseBrowserService) {
        this.databaseBrowserService = databaseBrowserService;
    }

    // GET /api/database-browser/{databaseName}/tables
    @GetMapping("/{databaseName}/tables")
    public List<Map<String, Object>> getTables(
            @PathVariable String databaseName) {

        return databaseBrowserService.getTables(databaseName);
    }

    // GET /api/database-browser/{databaseName}/tables/{tableName}/columns
    @GetMapping("/{databaseName}/tables/{tableName}/columns")
    public List<Map<String, Object>> getColumns(
            @PathVariable String databaseName,
            @PathVariable String tableName) {

        return databaseBrowserService.getColumns(
                databaseName,
                tableName);
    }

    // GET /api/database-browser/{databaseName}/tables/{tableName}/data
    @GetMapping("/{databaseName}/tables/{tableName}/data")
    public Map<String, Object> getTableData(
            @PathVariable String databaseName,
            @PathVariable String tableName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        return databaseBrowserService.getTableData(
                databaseName,
                tableName,
                page,
                size);
    }
}
