package com.gitui.core;

import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 登录时校验凭据是否真实可用：令牌走平台 API，私钥检查文件可解析。
 * 网络不可达时放行，避免离线环境无法登录。
 */
public final class CredentialProbe {

    private CredentialProbe() {
    }

    /** 返回 null 表示通过，否则返回给用户看的原因。 */
    public static String check(Account account) {
        if (account == null || account.isGuest() || account.getAuthType() == null
                || account.getAuthType().isEmpty()) {
            return null;
        }
        if (account.isSsh()) {
            return checkKey(account);
        }
        String secret = account.getPlainSecret();
        if (secret == null || secret.isEmpty()) {
            secret = CryptoUtil.decrypt(account.getSecretEnc());
        }
        if (secret == null || secret.trim().isEmpty()) {
            return "凭据为空，请填写访问令牌。";
        }
        if (account.getPlatform() == null || account.getPlatform().trim().isEmpty()) {
            return null;
        }
        String platform = account.getPlatform() == null ? "" : account.getPlatform().toLowerCase();
        try {
            if (platform.contains("gitee")) {
                return gitee(secret.trim());
            }
            if (platform.contains("github")) {
                return github(secret.trim());
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private static String gitee(String token) throws Exception {
        String url = "https://gitee.com/api/v5/user?access_token="
                + URLEncoder.encode(token, "UTF-8");
        int code = status(url, null);
        if (code == 200) {
            return null;
        }
        if (code == 401 || code == 403) {
            return "Gitee 令牌无效或已过期（HTTP " + code + "），请到「设置 → 私人令牌」重新生成。";
        }
        return null;
    }

    private static String github(String token) throws Exception {
        int code = status("https://api.github.com/user", "token " + token);
        if (code == 200) {
            return null;
        }
        if (code == 401) {
            return "GitHub 令牌无效或已过期（HTTP 401），请到 Settings → Developer settings 重新生成。";
        }
        if (code == 403) {
            return "GitHub 拒绝了本次请求（HTTP 403），可能是令牌权限不足或请求过于频繁。";
        }
        return null;
    }

    private static int status(String url, String authorization) throws Exception {
        java.util.Map<String, String> headers = null;
        if (authorization != null) {
            headers = new java.util.LinkedHashMap<>();
            headers.put("Authorization", authorization);
        }
        return HttpJson.call("GET", url, headers, null).status;
    }

    private static int unusedJdkStatus(String url, String authorization) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(6000);
        connection.setRequestProperty("User-Agent", "GitUI");
        connection.setRequestProperty("Accept", "application/json");
        if (authorization != null) {
            connection.setRequestProperty("Authorization", authorization);
        }
        try {
            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (stream != null) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8));
                while (reader.readLine() != null) {
                    // 读完以复用连接，内容本身不需要
                }
                reader.close();
            }
            return code;
        } finally {
            connection.disconnect();
        }
    }

    private static String checkKey(Account account) {
        String path = account.getSshKeyPath();
        if (path == null || path.trim().isEmpty()) {
            return "尚未选择 SSH 私钥文件。";
        }
        File file = new File(path);
        if (!file.isFile()) {
            return "私钥文件不存在：" + path;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new java.io.FileInputStream(file), StandardCharsets.UTF_8))) {
            String first = reader.readLine();
            if (first == null || !first.contains("PRIVATE KEY")) {
                return "该文件不像 OpenSSH / PEM 私钥（首行应包含 PRIVATE KEY）。";
            }
        } catch (Exception e) {
            return "无法读取私钥文件：" + e.getMessage();
        }
        return null;
    }
}
