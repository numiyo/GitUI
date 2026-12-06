package com.gitui.core;

import com.gitui.data.Account;

/** 远程地址与登录平台是否匹配的统一判断。 */
public final class RemoteGuard {

    private RemoteGuard() {
    }

    /** 返回 null 表示没问题，否则返回可直接展示的中文说明。 */
    public static String mismatch(String remoteUrl, Account account) {
        if (remoteUrl == null || remoteUrl.isEmpty() || account == null || account.isGuest()) {
            return null;
        }
        String platform = account.getPlatform() == null ? "" : account.getPlatform().toLowerCase();
        String target = remoteUrl.toLowerCase();
        if (target.contains("github.com") && platform.contains("gitee")) {
            return "远程地址是 github.com，但当前登录的是 Gitee 账号。"
                    + "请在「凭据」改用 GitHub 令牌登录，或到「远程同步」把地址改成 gitee.com 下的仓库。";
        }
        if (target.contains("gitee.com") && platform.contains("github")) {
            return "远程地址是 gitee.com，但当前登录的是 GitHub 账号。"
                    + "请在「凭据」改用 Gitee 私人令牌，或把地址改成 github.com 下的仓库。";
        }
        return null;
    }

    /** 远程地址所属平台，用于提示文案。 */
    public static String hostPlatform(String remoteUrl) {
        String target = remoteUrl == null ? "" : remoteUrl.toLowerCase();
        if (target.contains("github.com")) {
            return "GitHub";
        }
        if (target.contains("gitee.com")) {
            return "Gitee";
        }
        return "本地或其他";
    }
}
