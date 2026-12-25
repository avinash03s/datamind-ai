
package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.service.DatabaseDiscoveryService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/databases")
public class DatabaseController {

    private final DatabaseDiscoveryService databaseDiscoveryService;

    public DatabaseController(
            DatabaseDiscoveryService databaseDiscoveryService) {
        this.databaseDiscoveryService = databaseDiscoveryService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<Map<String, Object>> getDatabases() {
        return databaseDiscoveryService.discoverDatabases();
    }
}
