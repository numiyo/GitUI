package com.gitui.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * H2 嵌入式数据库：本地账号、操作日志、最近仓库与设置。
 */
public final class Db {

    private static final String URL = "jdbc:h2:./data/gitui;DB_CLOSE_DELAY=-1;AUTO_RECONNECT=TRUE";
    private static final String USER = "sa";
    private static final String PASSWORD = "";
    private static boolean initialized;

    private Db() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        try {
            java.io.File dir = new java.io.File("data");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            Class.forName("org.h2.Driver");
            try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS accounts ("
                        + "id BIGINT AUTO_INCREMENT PRIMARY KEY,"
                        + "platform VARCHAR(40) NOT NULL,"
                        + "username VARCHAR(120) NOT NULL,"
                        + "auth_type VARCHAR(16) NOT NULL,"
                        + "secret_enc CLOB,"
                        + "secret_hash VARCHAR(200),"
                        + "ssh_key_path VARCHAR(600),"
                        + "created_at TIMESTAMP NOT NULL,"
                        + "last_login_at TIMESTAMP,"
                        + "CONSTRAINT uk_account UNIQUE (platform, username))");
                statement.execute("CREATE TABLE IF NOT EXISTS op_logs ("
                        + "id BIGINT AUTO_INCREMENT PRIMARY KEY,"
                        + "ts TIMESTAMP NOT NULL,"
                        + "account VARCHAR(160),"
                        + "repo VARCHAR(600),"
                        + "action VARCHAR(60),"
                        + "detail CLOB,"
                        + "success BOOLEAN,"
                        + "duration_ms BIGINT)");
                statement.execute("CREATE TABLE IF NOT EXISTS recent_repos ("
                        + "id BIGINT AUTO_INCREMENT PRIMARY KEY,"
                        + "path VARCHAR(900) NOT NULL UNIQUE,"
                        + "name VARCHAR(200),"
                        + "last_opened TIMESTAMP NOT NULL)");
                statement.execute("CREATE TABLE IF NOT EXISTS settings ("
                        + "k VARCHAR(120) PRIMARY KEY,"
                        + "v VARCHAR(2000))");
            }
            initialized = true;
        } catch (Exception e) {
            throw new IllegalStateException("数据库初始化失败：" + e.getMessage(), e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static String getSetting(String key, String defaultValue) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT v FROM settings WHERE k = ?")) {
            statement.setString(1, key);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getString(1) : defaultValue;
            }
        } catch (SQLException e) {
            return defaultValue;
        }
    }

    public static void putSetting(String key, String value) {
        try (Connection connection = getConnection()) {
            try (PreparedStatement update = connection.prepareStatement("UPDATE settings SET v = ? WHERE k = ?")) {
                update.setString(1, value);
                update.setString(2, key);
                if (update.executeUpdate() == 0) {
                    try (PreparedStatement insert = connection.prepareStatement("INSERT INTO settings(k, v) VALUES (?, ?)")) {
                        insert.setString(1, key);
                        insert.setString(2, value);
                        insert.executeUpdate();
                    }
                }
            }
        } catch (SQLException ignored) {
        }
    }
}
