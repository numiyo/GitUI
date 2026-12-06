package com.gitui.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 最近打开的仓库记录。
 */
public final class RecentRepoStore {

    public static class RecentRepo {
        private final String path;
        private final String name;
        private final Date lastOpened;

        RecentRepo(String path, String name, Date lastOpened) {
            this.path = path;
            this.name = name;
            this.lastOpened = lastOpened;
        }

        public String getPath() {
            return path;
        }

        public String getName() {
            return name;
        }

        public Date getLastOpened() {
            return lastOpened;
        }
    }

    private RecentRepoStore() {
    }

    public static void touch(String path, String name) {
        try (Connection connection = Db.getConnection()) {
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE recent_repos SET name = ?, last_opened = ? WHERE path = ?")) {
                update.setString(1, name);
                update.setTimestamp(2, new Timestamp(System.currentTimeMillis()));
                update.setString(3, path);
                if (update.executeUpdate() == 0) {
                    try (PreparedStatement insert = connection.prepareStatement(
                            "INSERT INTO recent_repos(path, name, last_opened) VALUES (?, ?, ?)")) {
                        insert.setString(1, path);
                        insert.setString(2, name);
                        insert.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
                        insert.executeUpdate();
                    }
                }
            }
        } catch (SQLException ignored) {
        }
    }

    public static List<RecentRepo> list(int limit) {
        List<RecentRepo> list = new ArrayList<>();
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM recent_repos ORDER BY last_opened DESC LIMIT ?")) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(new RecentRepo(rs.getString("path"), rs.getString("name"),
                            rs.getTimestamp("last_opened")));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public static void remove(String path) {
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM recent_repos WHERE path = ?")) {
            statement.setString(1, path);
            statement.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
