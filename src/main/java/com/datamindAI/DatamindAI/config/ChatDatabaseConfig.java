
package com.datamindAI.DatamindAI.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@Configuration
public class ChatDatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatDatabaseConfig.class);

    private static final String CHAT_DATABASE = "datamind_app";

    @Value("${spring.datasource.url}")
    private String adminDatabaseUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Value("${datamind.chat.datasource.url}")
    private String chatDatabaseUrl;

    @Bean(name = "chatDataSource")
    public DataSource chatDataSource() throws SQLException {

        createDatabaseIfNotExists();

        return DataSourceBuilder.create()
                .driverClassName("org.postgresql.Driver")
                .url(chatDatabaseUrl)
                .username(username)
                .password(password)
                .build();
    }

    private void createDatabaseIfNotExists() throws SQLException {

        try (Connection connection = DriverManager.getConnection(
                adminDatabaseUrl, username, password)) {

            String checkSql =
                    "SELECT 1 FROM pg_database WHERE datname = ?";

            try (PreparedStatement statement =
                         connection.prepareStatement(checkSql)) {

                statement.setString(1, CHAT_DATABASE);

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        log.info("Chat database already exists.");
                        return;
                    }
                }
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE DATABASE " + CHAT_DATABASE);
                log.info("Chat database created successfully.");

            } catch (SQLException exception) {

                if (!"42P04".equals(exception.getSQLState())) {
                    log.error("Failed to create chat database.", exception);
                    throw exception;
                }

                log.info("Chat database was created by another application instance.");
            }
        }
    }
}
