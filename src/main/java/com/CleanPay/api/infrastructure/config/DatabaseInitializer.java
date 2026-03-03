package com.CleanPay.api.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@Component
public class DatabaseInitializer implements BeanFactoryPostProcessor, EnvironmentAware {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private static final String[] SYSTEM_DATABASES = {"postgres", "template1"};

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        String host = environment.getProperty("DB_HOST", "localhost");
        String port = environment.getProperty("DB_PORT", "6432");
        String dbName = environment.getProperty("DB_NAME", "postgres");
        String user = environment.getProperty("DB_USER", "postgres");
        String password = environment.getProperty("DB_PASSWORD", "postgres");

        createDatabaseIfNotExists(host, port, dbName, user, password);
    }

    private void createDatabaseIfNotExists(String host, String port, String dbName, String user, String password) {
        Connection connection = connectToSystemDatabase(host, port, user, password);

        if (connection == null) {
            log.error("Could not connect to any PostgreSQL system database. "
                    + "Database '{}' will not be auto-created.", dbName);
            return;
        }

        try (connection) {
            if (databaseExists(connection, dbName)) {
                log.info("Database '{}' already exists. Skipping creation.", dbName);
                return;
            }

            createDatabase(connection, dbName);
            log.info("Database '{}' created successfully.", dbName);
        } catch (SQLException e) {
            log.error("Error while checking/creating database '{}': {}", dbName, e.getMessage());
        }
    }

    private Connection connectToSystemDatabase(String host, String port, String user, String password) {
        for (String systemDb : SYSTEM_DATABASES) {
            String url = buildJdbcUrl(host, port, systemDb);
            try {
                log.debug("Attempting to connect to system database '{}'...", systemDb);
                Connection connection = DriverManager.getConnection(url, user, password);
                log.debug("Connected to system database '{}'.", systemDb);
                return connection;
            } catch (SQLException e) {
                log.warn("Could not connect to system database '{}': {}", systemDb, e.getMessage());
            }
        }
        return null;
    }

    private boolean databaseExists(Connection connection, String dbName) throws SQLException {
        String sql = "SELECT 1 FROM pg_database WHERE datname = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, dbName);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void createDatabase(Connection connection, String dbName) throws SQLException {
        String sql = "CREATE DATABASE \"" + dbName.replace("\"", "\"\"") + "\"";
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private String buildJdbcUrl(String host, String port, String dbName) {
        return "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
    }
}
