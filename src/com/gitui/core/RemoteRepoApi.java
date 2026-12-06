package com.gitui.core;

import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;

import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 在托管平台上创建（或复用）同名仓库。
 * 优先 JDK HTTP，TLS 失败时由 HttpJson 自动回退系统 curl（schannel）。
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
        String encoded = URLEncoder.encode(token, "UTF-8");
        String check = api + "/repos/" + user + "/" + name + "?access_token=" + encoded;
        HttpJson.Response exists = HttpJson.call("GET", check, null, null);
        if (exists.status == 200) {
            return "https://gitee.com/" + user + "/" + name + ".git";
        }
        String body = "{\"access_token\":\"" + token + "\",\"name\":\"" + name + "\",\"private\":"
                + priv + ",\"auto_init\":false}";
        HttpJson.Response created = HttpJson.call("POST", api + "/user/repos", null, body);
        if (created.status == 200 || created.status == 201) {
            return "https://gitee.com/" + user + "/" + name + ".git";
        }
        throw new IllegalStateException("Gitee 返回 HTTP " + created.status
                + "（仓库名可能已被占用）：" + trim(created.body));
    }

    private static String github(String user, String name, String token, boolean priv) throws Exception {
        String api = "https://api.github.com";
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Authorization", "token " + token);
        HttpJson.Response exists = HttpJson.call("GET", api + "/repos/" + user + "/" + name, headers, null);
        if (exists.status == 200) {
            return "https://github.com/" + user + "/" + name + ".git";
        }
        String body = "{\"name\":\"" + name + "\",\"private\":" + priv + ",\"auto_init\":false}";
        HttpJson.Response created = HttpJson.call("POST", api + "/user/repos", headers, body);
        if (created.status == 201) {
            return "https://github.com/" + user + "/" + name + ".git";
        }
        throw new IllegalStateException("GitHub 返回 HTTP " + created.status
                + "（仓库名可能已被占用）：" + trim(created.body));
    }

    private static String trim(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String one = text.replace('\n', ' ').replace('\r', ' ');
        return one.length() > 160 ? one.substring(0, 160) + "…" : one;
    }
}
