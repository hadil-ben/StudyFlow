package com.studyflow.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates and initializes StudyFlow's local SQLite database. */
public final class DatabaseManager {

    private static final Path DATABASE_DIRECTORY = Path.of("data");
    private static final Path DATABASE_FILE = DATABASE_DIRECTORY.resolve("studyflow.db");
    private static final String JDBC_URL = "jdbc:sqlite:" + DATABASE_FILE;

    private DatabaseManager() {
    }

    /** Opens a connection to {@code data/studyflow.db}, creating its directory if needed. */
    public static Connection getConnection() throws SQLException {
        try {
            Files.createDirectories(DATABASE_DIRECTORY);
        } catch (IOException e) {
            throw new SQLException("Could not create database directory: " + DATABASE_DIRECTORY, e);
        }
        return DriverManager.getConnection(JDBC_URL);
    }

    /** Creates the initial tables when they are absent. Safe to call more than once. */
    public static void initializeDatabase() throws SQLException {
        String[] createStatements = {
                "CREATE TABLE IF NOT EXISTS tasks ("
                        + "id TEXT PRIMARY KEY NOT NULL, "
                        + "title TEXT NOT NULL, "
                        + "description TEXT NOT NULL, "
                        + "due_date TEXT NOT NULL, "
                        + "status TEXT NOT NULL CHECK (status IN ('PENDING', 'COMPLETED'))"
                        + ")",
                "CREATE TABLE IF NOT EXISTS reminders ("
                        + "id TEXT PRIMARY KEY NOT NULL, "
                        + "message TEXT, "
                        + "trigger_time TEXT, "
                        + "triggered INTEGER NOT NULL CHECK (triggered IN (0, 1)), "
                        + "cancelled INTEGER NOT NULL CHECK (cancelled IN (0, 1))"
                        + ")",
                "CREATE TABLE IF NOT EXISTS notifications ("
                        + "id TEXT PRIMARY KEY NOT NULL, "
                        + "source_id TEXT NOT NULL, "
                        + "source_title TEXT NOT NULL, "
                        + "source TEXT NOT NULL CHECK (source IN ('TASK', 'REMINDER')), "
                        + "type TEXT NOT NULL CHECK (type IN ('UPCOMING_DEADLINE', 'DUE_TODAY', 'OVERDUE', 'COMPLETED', 'REMINDER_DUE')), "
                        + "message TEXT NOT NULL, "
                        + "timestamp TEXT NOT NULL, "
                        + "read INTEGER NOT NULL CHECK (read IN (0, 1))"
                        + ")"
        };

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : createStatements) {
                statement.executeUpdate(sql);
            }
        }
    }
}
