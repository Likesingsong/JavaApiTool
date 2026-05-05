/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * DatabaseManager - SQLite数据库管理器
 * 负责数据库连接管理、Schema初始化和版本数据清理。
 * 采用单连接复用模式，WAL日志模式提升并发读性能。
 */
package com.javaapi.viewer.db;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private static DatabaseManager instance;
    private final String dbPath;
    private Connection persistentConnection;

    private DatabaseManager() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC driver not found", e);
        }
        String userHome = System.getProperty("user.home");
        Path dataDir = Paths.get(userHome, ".java-api-viewer");
        File dir = dataDir.toFile();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        this.dbPath = dataDir.resolve("api_index.db").toString();
        initSchema();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (persistentConnection == null || persistentConnection.isClosed()) {
            persistentConnection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            try (Statement stmt = persistentConnection.createStatement()) {
                stmt.executeUpdate("PRAGMA journal_mode=WAL");
                stmt.executeUpdate("PRAGMA busy_timeout=5000");
                stmt.executeUpdate("PRAGMA synchronous=NORMAL");
            }
        }
        return persistentConnection;
    }

    public synchronized void closeConnection() {
        if (persistentConnection != null) {
            try {
                if (!persistentConnection.isClosed()) {
                    persistentConnection.close();
                }
            } catch (SQLException e) {
                // ignore close exception
            }
            persistentConnection = null;
        }
    }

    private void initSchema() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS packages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    package_name TEXT NOT NULL,
                    version TEXT NOT NULL,
                    description TEXT,
                    UNIQUE(package_name, version)
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS classes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    class_name TEXT NOT NULL,
                    package_name TEXT NOT NULL,
                    qualified_name TEXT NOT NULL,
                    version TEXT NOT NULL,
                    type TEXT NOT NULL DEFAULT 'class',
                    description TEXT,
                    relative_url TEXT,
                    deprecated INTEGER DEFAULT 0,
                    UNIQUE(qualified_name, version)
                )
            """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS favorites (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    qualified_name TEXT NOT NULL,
                    version TEXT NOT NULL,
                    group_name TEXT DEFAULT 'default',
                    created_at INTEGER NOT NULL,
                    UNIQUE(qualified_name, version)
                )
            """);

            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_classes_version ON classes(version)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_classes_qualified ON classes(qualified_name, version)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_classes_name ON classes(class_name)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_classes_package ON classes(package_name, version)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_packages_version ON packages(version)");

        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema", e);
        }
    }

    public void clearVersionData(String version) {
        String[] tables = {"classes", "packages"};
        try {
            Connection conn = getConnection();
            for (String table : tables) {
                try (java.sql.PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM " + table + " WHERE version = ?")) {
                    ps.setString(1, version);
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to clear version data", e);
        }
    }
}
