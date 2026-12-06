package com.gitui.data;

import java.io.File;

/**
 * 登录状态记忆：只保存账号标识与上次仓库路径，
 * 令牌/口令始终以 AES-GCM 密文躺在 accounts 表里，本类不写任何明文。
 */
public final class SessionStore {

    private SessionStore() {
    }

    public static void save(Account account) {
        if (account == null || account.isGuest()) {
            clear();
            return;
        }
        Db.putSetting("session.platform", account.getPlatform());
        Db.putSetting("session.username", account.getUsername());
    }

    public static void rememberRepo(File dir) {
        if (dir != null) {
            Db.putSetting("session.repo", dir.getAbsolutePath());
        }
    }

    public static Account restore() {
        String platform = Db.getSetting("session.platform", "");
        String username = Db.getSetting("session.username", "");
        if (platform.isEmpty() || username.isEmpty()) {
            return null;
        }
        Account account = AccountStore.findBy(platform, username);
        if (account == null) {
            return null;
        }
        if (Account.AUTH_TOKEN.equals(account.getAuthType())) {
            account.setPlainSecret(CryptoUtil.decrypt(account.getSecretEnc()));
        } else if (Account.AUTH_SSH.equals(account.getAuthType())) {
            account.setPassphrase(CryptoUtil.decrypt(account.getSecretEnc()));
        }
        String stored = account.getSecretEnc();
        if (stored != null && !stored.startsWith("v2:")
                && (account.getPlainSecret() != null || account.getPassphrase() != null)) {
            String secret = account.isSsh() ? account.getPassphrase() : account.getPlainSecret();
            if (secret != null && !secret.isEmpty()) {
                account.setSecretEnc(CryptoUtil.encrypt(secret));
                AccountStore.update(account);
            }
        }
        return account;
    }

    public static File lastRepo() {
        String path = Db.getSetting("session.repo", "");
        return path.isEmpty() ? null : new File(path);
    }

    public static void clear() {
        Db.putSetting("session.platform", "");
        Db.putSetting("session.username", "");
    }
}
