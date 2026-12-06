package com.gitui.data;

import java.util.Date;

/**
 * 本地账号（GitHub / Gitee / 自定义，令牌或 SSH 私钥认证）。
 */
public class Account {

    public static final String AUTH_TOKEN = "TOKEN";
    public static final String AUTH_SSH = "SSH";
    public static final String AUTH_GUEST = "GUEST";

    private long id;
    private String platform;
    private String username;
    private String authType;
    private String secretEnc;
    private String secretHash;
    private String sshKeyPath;
    private Date createdAt;
    private Date lastLoginAt;

    private String plainSecret;
    private String passphrase;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAuthType() {
        return authType;
    }

    public void setAuthType(String authType) {
        this.authType = authType;
    }

    public String getSecretEnc() {
        return secretEnc;
    }

    public void setSecretEnc(String secretEnc) {
        this.secretEnc = secretEnc;
    }

    public String getSecretHash() {
        return secretHash;
    }

    public void setSecretHash(String secretHash) {
        this.secretHash = secretHash;
    }

    public String getSshKeyPath() {
        return sshKeyPath;
    }

    public void setSshKeyPath(String sshKeyPath) {
        this.sshKeyPath = sshKeyPath;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Date lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public String getPlainSecret() {
        return plainSecret;
    }

    public void setPlainSecret(String plainSecret) {
        this.plainSecret = plainSecret;
    }

    public String getPassphrase() {
        return passphrase;
    }

    public void setPassphrase(String passphrase) {
        this.passphrase = passphrase;
    }

    public boolean isGuest() {
        return AUTH_GUEST.equals(authType);
    }

    public boolean isSsh() {
        return AUTH_SSH.equals(authType);
    }

    public String label() {
        if (isGuest()) {
            return "本地访客";
        }
        return username + " · " + platform;
    }
}
