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
 * 本地账号存取。
 */
public final class AccountStore {

    private AccountStore() {
    }

    public static Account findBy(String platform, String username) {
        String sql = "SELECT * FROM accounts WHERE platform = ? AND username = ?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, platform);
            statement.setString(2, username);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            return null;
        }
    }

    public static Account insert(Account account) {
        String sql = "INSERT INTO accounts(platform, username, auth_type, secret_enc, secret_hash,"
                + " ssh_key_path, created_at, last_login_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            Date now = new Date();
            statement.setString(1, account.getPlatform());
            statement.setString(2, account.getUsername());
            statement.setString(3, account.getAuthType());
            statement.setString(4, account.getSecretEnc());
            statement.setString(5, account.getSecretHash());
            statement.setString(6, account.getSshKeyPath());
            statement.setTimestamp(7, new Timestamp(now.getTime()));
            statement.setTimestamp(8, new Timestamp(now.getTime()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    account.setId(keys.getLong(1));
                }
            }
            account.setCreatedAt(now);
            account.setLastLoginAt(now);
            return account;
        } catch (SQLException e) {
            throw new IllegalStateException("保存账号失败：" + e.getMessage(), e);
        }
    }

    /** 更新已有账号的认证方式与凭据。 */
    public static void update(Account account) {
        String sql = "UPDATE accounts SET auth_type=?, secret_enc=?, secret_hash=?, ssh_key_path=?"
                + " WHERE id=?";
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, account.getAuthType());
            statement.setString(2, account.getSecretEnc());
            statement.setString(3, account.getSecretHash());
            statement.setString(4, account.getSshKeyPath());
            statement.setLong(5, account.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新凭据失败：" + e.getMessage(), e);
        }
    }

    public static void touchLogin(Account account) {
        if (account == null || account.getId() <= 0) {
            return;
        }
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE accounts SET last_login_at = ? WHERE id = ?")) {
            statement.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
            statement.setLong(2, account.getId());
            statement.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public static List<Account> listAll() {
        List<Account> list = new ArrayList<>();
        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM accounts ORDER BY last_login_at DESC")) {
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(read(rs));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    private static Account read(ResultSet rs) throws SQLException {
        Account account = new Account();
        account.setId(rs.getLong("id"));
        account.setPlatform(rs.getString("platform"));
        account.setUsername(rs.getString("username"));
        account.setAuthType(rs.getString("auth_type"));
        account.setSecretEnc(rs.getString("secret_enc"));
        account.setSecretHash(rs.getString("secret_hash"));
        account.setSshKeyPath(rs.getString("ssh_key_path"));
        account.setCreatedAt(rs.getTimestamp("created_at"));
        account.setLastLoginAt(rs.getTimestamp("last_login_at"));
        return account;
    }
}
