package com.CleanPay.api.infrastructure.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseInitializerTest {

    private DatabaseInitializer databaseInitializer;
    private Environment environment;
    private ConfigurableListableBeanFactory beanFactory;

    @BeforeEach
    void setUp() {
        databaseInitializer = new DatabaseInitializer();
        environment = mock(Environment.class);
        beanFactory = mock(ConfigurableListableBeanFactory.class);

        when(environment.getProperty("DB_HOST", "localhost")).thenReturn("localhost");
        when(environment.getProperty("DB_PORT", "6432")).thenReturn("6432");
        when(environment.getProperty("DB_NAME", "postgres")).thenReturn("cleanpay");
        when(environment.getProperty("DB_USER", "postgres")).thenReturn("user");
        when(environment.getProperty("DB_PASSWORD", "postgres")).thenReturn("pass");

        databaseInitializer.setEnvironment(environment);
    }

    @Nested
    @DisplayName("Criação automática do banco de dados")
    class CreateDatabaseIfNotExists {

        @Test
        @DisplayName("Deve pular criação quando o banco já existe")
        void shouldSkipCreationWhenDatabaseAlreadyExists() throws SQLException {
            Connection connection = mock(Connection.class);
            PreparedStatement preparedStatement = mock(PreparedStatement.class);
            ResultSet resultSet = mock(ResultSet.class);

            when(resultSet.next()).thenReturn(true);
            when(preparedStatement.executeQuery()).thenReturn(resultSet);
            when(connection.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?"))
                    .thenReturn(preparedStatement);

            try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class)) {
                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/postgres"), eq("user"), eq("pass")))
                        .thenReturn(connection);

                databaseInitializer.postProcessBeanFactory(beanFactory);

                verify(connection, never()).createStatement();
                verify(preparedStatement).setString(1, "cleanpay");
            }
        }

        @Test
        @DisplayName("Deve criar o banco quando ele não existe")
        void shouldCreateDatabaseWhenItDoesNotExist() throws SQLException {
            Connection connection = mock(Connection.class);
            PreparedStatement preparedStatement = mock(PreparedStatement.class);
            ResultSet resultSet = mock(ResultSet.class);
            Statement statement = mock(Statement.class);

            when(resultSet.next()).thenReturn(false);
            when(preparedStatement.executeQuery()).thenReturn(resultSet);
            when(connection.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?"))
                    .thenReturn(preparedStatement);
            when(connection.createStatement()).thenReturn(statement);

            try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class)) {
                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/postgres"), eq("user"), eq("pass")))
                        .thenReturn(connection);

                databaseInitializer.postProcessBeanFactory(beanFactory);

                verify(statement).executeUpdate("CREATE DATABASE \"cleanpay\"");
            }
        }

        @Test
        @DisplayName("Deve usar segundo system database quando o primeiro falha")
        void shouldFallbackToSecondSystemDatabase() throws SQLException {
            Connection connection = mock(Connection.class);
            PreparedStatement preparedStatement = mock(PreparedStatement.class);
            ResultSet resultSet = mock(ResultSet.class);

            when(resultSet.next()).thenReturn(true);
            when(preparedStatement.executeQuery()).thenReturn(resultSet);
            when(connection.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?"))
                    .thenReturn(preparedStatement);

            SQLException sqlException = new SQLException("Connection refused");

            try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class)) {
                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/postgres"), eq("user"), eq("pass")))
                        .thenThrow(sqlException);

                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/template1"), eq("user"), eq("pass")))
                        .thenReturn(connection);

                databaseInitializer.postProcessBeanFactory(beanFactory);

                verify(preparedStatement).setString(1, "cleanpay");
            }
        }

        @Test
        @DisplayName("Deve tratar erro graciosamente quando nenhum system database está acessível")
        void shouldHandleGracefullyWhenNoSystemDatabaseAvailable() {
            SQLException sqlException = new SQLException("Connection refused");

            try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class)) {
                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/postgres"), eq("user"), eq("pass")))
                        .thenThrow(sqlException);

                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/template1"), eq("user"), eq("pass")))
                        .thenThrow(sqlException);

                databaseInitializer.postProcessBeanFactory(beanFactory);

                // Não deve lançar exceção — apenas logar o erro
            }
        }

        @Test
        @DisplayName("Deve tratar SQLException durante verificação/criação do banco")
        void shouldHandleSqlExceptionDuringCheckOrCreate() throws SQLException {
            Connection connection = mock(Connection.class);

            when(connection.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?"))
                    .thenThrow(new SQLException("Query failed"));

            try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class)) {
                driverManagerMock.when(() -> DriverManager.getConnection(
                        eq("jdbc:postgresql://localhost:6432/postgres"), eq("user"), eq("pass")))
                        .thenReturn(connection);

                databaseInitializer.postProcessBeanFactory(beanFactory);

                // Não deve lançar exceção — apenas logar o erro
            }
        }
    }
}
