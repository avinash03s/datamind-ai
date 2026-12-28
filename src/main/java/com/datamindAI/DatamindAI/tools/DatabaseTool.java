
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.service.DatabaseDiscoveryService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**My DatabaseTool is responsible for database discovery.
   When a user asks about available databases, the AI agent calls this tool.
   The tool communicates with DatabaseDiscoveryService, retrieves the available
   databases, and returns structured information to the agent.
   The AI then presents the results in a user-friendly format.*/
@Component
@RequiredArgsConstructor
public class DatabaseTool {

    private final DatabaseDiscoveryService databaseDiscoveryService;

    @Schema(name = "handleDatabaseRequest", description = """
            Retrieves all available user-connected PostgreSQL databases.

            Use this tool when:
            1. The user asks to list or discover available databases.
            2. The user mentions a database using a partial name,
               short name or descriptive name.
            3. The actual database name needs to be identified
               before performing database operations.

            Always use the actual database_name returned by this tool
            in subsequent database tool calls.

            Never invent or assume database names.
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
