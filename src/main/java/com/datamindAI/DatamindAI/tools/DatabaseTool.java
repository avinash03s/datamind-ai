
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DatabaseDiscoveryService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DatabaseTool {

    private final DatabaseDiscoveryService databaseDiscoveryService;

    @Schema(name = "handleDatabaseRequest",
            description = """
                    Retrieves available PostgreSQL databases.
                    Use this tool when the user asks to list or discover databases.
                    """)
    public Map<String, Object> handleDatabaseRequest(@Schema(name = "request", description = "The user's database discovery request.") String request) {

        try {

            List<Map<String, Object>> databases = databaseDiscoveryService.discoverDatabases();
            Map<String, Object> result = new HashMap<>();
            result.put("status", "success");
            result.put("request", request);
            result.put("total_databases", databases.size());
            result.put("databases", databases);

            return result;

        } catch (Exception exception) {

            return Map.of("status", "error", "message", "Unable to retrieve databases.", "error", exception.getMessage());
        }
    }
}
