package com.gitui.core;

import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 在托管平台上创建（或复用）同名仓库，返回可用于 git 的 https 地址。
 * 目前支持 GitHub 与 Gitee 的令牌认证。
 */
public final class RemoteRepoApi {

    private RemoteRepoApi() {
    }

    public static boolean supported(Account account) {
        if (account == null || account.isGuest() || account.isSsh()) {
            return false;
        }
        String platform = account.getPlatform() == null ? "" : account.getPlatform().toLowerCase();
        return platform.contains("gitee") || platform.contains("github");
    }

    /** 返回远程仓库的 https 地址；已存在则直接复用。 */
    public static String ensure(Account account, String name, boolean priv) {
        if (!supported(account)) {
            throw new IllegalStateException("当前登录方式不支持自动创建远程仓库，请改用访问令牌登录。");
        }
        String token = account.getPlainSecret();
        if (token == null || token.isEmpty()) {
            token = CryptoUtil.decrypt(account.getSecretEnc());
        }
        if (token == null || token.isEmpty()) {
            throw new IllegalStateException("缺少访问令牌，无法创建远程仓库。");
        }
        String platform = account.getPlatform().toLowerCase();
        String user = account.getUsername();
        try {
            if (platform.contains("gitee")) {
                return gitee(user, name, token, priv);
            }
            return github(user, name, token, priv);
        } catch (Exception e) {
            throw new IllegalStateException("创建远程仓库失败：" + e.getMessage(), e);
        }
    }

    private static String gitee(String user, String name, String token, boolean priv) throws Exception {
        String api = "https://gitee.com/api/v5";
        String t = URLEncoder.encode(token, "UTF-8");
        int exists = status(api + "/repos/" + user + "/" + name + "?access_token=" + t, null, "GET", null);
        if (exists == 200) {
            return "https://gitee.com/" + user + "/" + name + ".git";
        }
        String body = "{\"access_token\":\"" + token + "\",\"name\":\"" + name + "\",\"private\":"
                + priv + ",\"auto_init\":false}";
        int created = status(api + "/user/repos", null, "POST", body);
        if (created == 201 || created == 200) {
            return "https://gitee.com/" + user + "/" + name + ".git";
        }
        throw new IllegalStateException("Gitee 返回 HTTP " + created + "（仓库名可能已被占用）");
    }

    private static String github(String user, String name, String token, boolean priv) throws Exception {
        String api = "https://api.github.com";
        int exists = status(api + "/repos/" + user + "/" + name, "token " + token, "GET", null);
        if (exists == 200) {
            return "https://github.com/" + user + "/" + name + ".git";
        }
        String body = "{\"name\":\"" + name + "\",\"private\":" + priv + ",\"auto_init\":false}";
        int created = status(api + "/user/repos", "token " + token, "POST", body);
        if (created == 201) {
            return "https://github.com/" + user + "/" + name + ".git";
        }
        throw new IllegalStateException("GitHub 返回 HTTP " + created + "（仓库名可能已被占用）");
    }

    private static int status(String url, String authorization, String method, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("User-Agent", "GitUI");
        connection.setRequestProperty("Accept", "application/json");
        if (authorization != null) {
            connection.setRequestProperty("Authorization", authorization);
        }
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        try {
            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream != null) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8));
                while (reader.readLine() != null) {
                    // 读空以复用连接
                }
                reader.close();
            }
            return code;
        } finally {
            connection.disconnect();
        }
    }
}
