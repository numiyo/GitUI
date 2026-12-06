package com.gitui.core;

/**
 * 对用户友好的 Git 异常。
 */
public class GitException extends RuntimeException {

    public GitException(String message) {
        super(message);
    }

    public GitException(String message, Throwable cause) {
        super(message, cause);
    }

    public static GitException of(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null
                && (cause.getMessage() == null || cause.getMessage().isEmpty())) {
            cause = cause.getCause();
        }
        String raw = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        String lower = raw.toLowerCase();

        String friendly;
        if (lower.contains("not authorized") || lower.contains("authentication is required")
                || lower.contains("401") || lower.contains("auth fail")
                || lower.contains("invalid credentials") || lower.contains("permission denied (publickey)")) {
            friendly = "认证失败：请检查账号与令牌/私钥是否正确。GitHub/Gitee 推送请使用访问令牌（Personal Access Token），而不是登录密码。";
        } else if (lower.contains("non-fast-forward") || lower.contains("rejected")
                || lower.contains("not a simple fast-forward")) {
            friendly = "推送被拒绝：远端存在本地没有的新提交，请先执行“拉取”。如确认覆盖远端，可勾选“强制推送”。";
        } else if (lower.contains("no head") || lower.contains("nohead")) {
            friendly = "当前仓库还没有任何提交，请先完成首次提交。";
        } else if (lower.contains("empty commit")) {
            friendly = "没有可提交的更改。请先暂存（Stage）文件。";
        } else if (lower.contains("merge conflict") || lower.contains("conflict")) {
            friendly = "操作产生冲突：请在“工作区”中查看冲突文件，解决冲突后再提交。";
        } else if (lower.contains("not a git repository") || lower.contains("repository not found")
                && !lower.contains("remote")) {
            friendly = "所选目录不是有效的 Git 仓库，请选择包含 .git 的文件夹或先初始化仓库。";
        } else if (lower.contains("unknownhost") || lower.contains("unknown host")) {
            friendly = "网络错误：无法解析远程主机，请检查网络连接或代理设置。";
        } else if (lower.contains("connection refused") || lower.contains("connection timed out")
                || lower.contains("timeout")) {
            friendly = "网络错误：连接远程仓库超时，请稍后重试。";
        } else if (lower.contains("repository not found")) {
            friendly = "远端仓库不存在：请检查仓库地址是否正确，以及账号是否有访问权限。";
        } else if (lower.contains("jsch")) {
            friendly = "SSH 连接失败：请确认私钥文件路径、私钥口令，以及远端地址为 SSH 格式（git@host:owner/repo.git）。";
        } else {
            friendly = "操作失败：" + raw;
        }
        return new GitException(friendly, error);
    }
}
