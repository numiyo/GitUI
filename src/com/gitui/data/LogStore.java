package com.gitui.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志存取。
 */
public final class LogStore {

    private LogStore() {
    }

    public static void insert(LogEntry entry) {
        String sql = "INSERT INTO op_logs(ts, account, repo, action, detail, success, duration_ms)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            long millis = entry.getTime() == null ? System.currentTimeMillis() : entry.getTime().getTime();
            statement.setTimestamp(1, new Timestamp(millis));
            statement.setString(2, entry.getAccount() == null ? "" : entry.getAccount());
            statement.setString(3, entry.getRepo() == null ? "" : entry.getRepo());
            statement.setString(4, entry.getAction() == null ? "" : entry.getAction());
            statement.setString(5, entry.getDetail() == null ? "" : entry.getDetail());
            statement.setBoolean(6, entry.isSuccess());
            statement.setLong(7, entry.getDurationMs());
            statement.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public static List<LogEntry> listRecent(int limit) {
        List<LogEntry> list = new ArrayList<>();
        String sql = "SELECT * FROM op_logs ORDER BY ts DESC, id DESC LIMIT ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    LogEntry entry = new LogEntry();
                    entry.setId(rs.getLong("id"));
                    entry.setTime(rs.getTimestamp("ts"));
                    entry.setAccount(rs.getString("account"));
                    entry.setRepo(rs.getString("repo"));
                    entry.setAction(rs.getString("action"));
                    entry.setDetail(rs.getString("detail"));
                    entry.setSuccess(rs.getBoolean("success"));
                    entry.setDurationMs(rs.getLong("duration_ms"));
                    list.add(entry);
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public static int count() {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM op_logs");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }

    public static void clear() {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM op_logs")) {
            statement.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
