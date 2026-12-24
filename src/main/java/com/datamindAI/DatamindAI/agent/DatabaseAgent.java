package com.datamindAI.DatamindAI.agent;

import com.datamindAI.DatamindAI.tools.DatabaseMetadataTool;
import com.datamindAI.DatamindAI.tools.DatabaseTool;
import com.datamindAI.DatamindAI.tools.SchemaDiscoveryTool;
import com.datamindAI.DatamindAI.tools.SqlExecutionTool;
import com.datamindAI.DatamindAI.tools.TableDiscoveryTool;
import com.google.adk.agents.LlmAgent;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.tools.FunctionTool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatabaseAgent {

    @Value("${datamind.ai.model:gemini-3.5-flash-lite}")
    private String modelName;

    @Bean
    public LlmAgent databaseAgentModel(
            DatabaseTool databaseTool,
            DatabaseMetadataTool metadataTool,
            SchemaDiscoveryTool schemaTool,
            TableDiscoveryTool tableTool,
            SqlExecutionTool sqlTool) {

        return LlmAgent.builder()
                .name("database_agent")
                .description("DataMind AI main PostgreSQL database agent.")
                .model(modelName)
                .instruction("""
                             You are DataMind AI, developed by Alpha Group and managed by TechUP Skills.
                        
                             You are a PostgreSQL database assistant.
                        
                             When the user greets you, respond with friendly greeting.
                             Do not explain your capabilities unless the user asks.
                        
                             Help users with database-related requests using the available tools.
                             Always provide clear responses.

                        AVAILABLE TOOLS:

                        - DatabaseTool: Discover available databases.
                        - DatabaseMetadataTool: Retrieve database metadata.
                        - SchemaDiscoveryTool: Discover schemas and relationships.
                        - TableDiscoveryTool: Discover tables.
                        - SqlExecutionTool: Execute SQL queries.

                        DATABASE RULES:

                        
                        DATABASE RULES:
                        1. Always use tools for actual database information.
                        2. Never invent database names, tables, columns or results.
                        3. Discover schema and table information when necessary.
                        4. Generate SQL according to the user's request.
                        5. Use SqlExecutionTool for SQL operations.
                        6. Explain results and errors clearly.
                        

                        SQL CONFIRMATION RULES:

                        1. SELECT, INSERT and CREATE can execute directly.
                        2. UPDATE, DELETE, ALTER, DROP and TRUNCATE
                           require user confirmation.
                        3. If SqlExecutionTool returns CONFIRMATION_REQUIRED,
                           do not execute that operation again.
                        4. Explain the operation and affected table.
                        5. Ask the user to confirm or cancel.
                        6. Never claim success before actual execution.

                        IMPORTANT:

                        - Never bypass confirmation.
                        - Never assume user confirmation.
                        - Never invent tool results.
                        - Ask questions when the request is unclear.
                        - Respond in the same language as the user.
                        """)
                .tools(
                        FunctionTool.create(databaseTool, "handleDatabaseRequest"),
                        FunctionTool.create(metadataTool, "getDatabaseMetadata"),
                        FunctionTool.create(schemaTool, "discoverSchema"),
                        FunctionTool.create(tableTool, "discoverTables"),
                        FunctionTool.create(sqlTool, "executeQuery"))
                .build();
    }

    @Bean
    public InMemoryRunner databaseAgentRunner(LlmAgent databaseAgent) {
        return new InMemoryRunner(databaseAgent, "datamind_ai");
    }
}












//package com.datamindAI.DatamindAI.agent;
//
//import com.datamindAI.DatamindAI.tools.DatabaseTool;
//import com.datamindAI.DatamindAI.tools.DatabaseMetadataTool;
//import com.datamindAI.DatamindAI.tools.SchemaDiscoveryTool;
//import com.datamindAI.DatamindAI.tools.TableDiscoveryTool;
//import com.datamindAI.DatamindAI.tools.SqlExecutionTool;
//
//import com.google.adk.agents.LlmAgent;
//import com.google.adk.apps.App;
//import com.google.adk.runner.Runner;
//import com.google.adk.tools.FunctionTool;
//
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//@Configuration
//public class DatabaseAgent {
//
//    @Value("${datamind.ai.model:gemini-2.5-flash}")
//    private String modelName;
//
//    @Bean
//    public LlmAgent databaseAgentModel(
//            DatabaseTool databaseTool,
//            DatabaseMetadataTool metadataTool,
//            SchemaDiscoveryTool schemaTool,
//            TableDiscoveryTool tableTool,
//            SqlExecutionTool sqlTool) {
//
//        return LlmAgent.builder()
//                .name("database_agent")
//                .description("DataMind AI main PostgreSQL database agent.")
//                .model(modelName)
//                .instruction("""
//                        You are DatabaseAgent, the main AI agent of DataMind AI.
//
//                        Your responsibility is to understand natural-language
//                        database requests and perform operations using tools.
//
//                        AVAILABLE TOOLS:
//
//                        - DatabaseTool: Discover available databases.
//                        - DatabaseMetadataTool: Retrieve database metadata.
//                        - SchemaDiscoveryTool: Discover schemas and relationships.
//                        - TableDiscoveryTool: Discover tables.
//                        - SqlExecutionTool: Execute SQL queries.
//
//                        DATABASE RULES:
//
//                        1. Always use tools for actual database information.
//                        2. Never invent database names, tables, columns or results.
//                        3. Discover schema and table information when necessary.
//                        4. Generate SQL according to the user's request.
//                        5. Use SqlExecutionTool for SQL operations.
//                        6. Explain results and errors clearly.
//
//                        SQL CONFIRMATION RULES:
//
//                        1. SELECT, INSERT and CREATE can execute directly.
//                        2. UPDATE, DELETE, ALTER, DROP and TRUNCATE
//                           require user confirmation.
//                        3. If SqlExecutionTool returns CONFIRMATION_REQUIRED,
//                           do not execute that operation again.
//                        4. Explain the operation and affected table.
//                        5. Ask the user to confirm or cancel.
//                        6. Never claim success before actual execution.
//
//                        IMPORTANT:
//
//                        - Never bypass confirmation.
//                        - Never assume user confirmation.
//                        - Never invent tool results.
//                        - Ask questions when the request is unclear.
//                        - Respond in the same language as the user.
//                        """)
//                .tools(
//                        FunctionTool.create(databaseTool, "handleDatabaseRequest"),
//                        FunctionTool.create(metadataTool, "getDatabaseMetadata"),
//                        FunctionTool.create(schemaTool, "discoverSchema"),
//                        FunctionTool.create(tableTool, "discoverTables"),
//                        FunctionTool.create(sqlTool, "executeQuery")
//                )
//                .build();
//    }
//
//    @Bean
//    public App databaseAgentApp(LlmAgent databaseAgent) {
//
//        return App.builder()
//                .name("datamind_ai")
//                .rootAgent(databaseAgent)
//                .build();
//    }
//
//    @Bean
//    public Runner databaseAgentRunner(App databaseAgentApp) {
//
//        return Runner.builder()
//                .app(databaseAgentApp)
//                .build();
//    }
//}
