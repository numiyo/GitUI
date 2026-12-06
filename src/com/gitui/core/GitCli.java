package com.gitui.core;

import com.gitui.data.Account;
import com.gitui.data.CryptoUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 系统 Git 命令回退：
 * 1) JSch 不支持的私钥格式（如 OpenSSH 新格式）；
 * 2) JGit 在部分 Windows 环境下 HTTPS 握手失败时，改用 schannel 后端。
 */
public final class GitCli {

    public static class Result {
        public final int exitCode;
        public final String output;

        Result(int exitCode, String output) {
            this.exitCode = exitCode;
            this.output = output;
        }

        public boolean ok() {
            return exitCode == 0;
        }
    }

    private GitCli() {
    }

    public static Result run(File workTree, Account account, String... args) {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(Arrays.asList(args));
        return exec(command, workTree, account, false);
    }

    /** HTTPS 回退：强制使用 Windows 证书栈（schannel）并用令牌做 Basic 认证。 */
    public static Result runHttps(File workTree, Account account, String... args) {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("-c");
        command.add("http.sslBackend=schannel");
        String token = tokenOf(account);
        if (token != null && !token.isEmpty()) {
            String basic = Base64.getEncoder().encodeToString(
                    ("x-access-token:" + token).getBytes(StandardCharsets.UTF_8));
            command.add("-c");
            command.add("http.extraheader=Authorization: Basic " + basic);
        }
        command.addAll(Arrays.asList(args));
        return exec(command, workTree, account, false);
    }

    private static Result exec(List<String> command, File workTree, Account account, boolean unused) {
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            if (workTree != null) {
                builder.directory(workTree);
            }
            builder.redirectErrorStream(true);
            if (account != null && account.isSsh() && account.getSshKeyPath() != null) {
                builder.environment().put("GIT_SSH_COMMAND",
                        "ssh -i \"" + account.getSshKeyPath() + "\" -o StrictHostKeyChecking=no");
            }
            Process process = builder.start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), Charset.defaultCharset()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }
            boolean finished = process.waitFor(240, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new Result(-1, "系统 Git 命令超时（240 秒）。");
            }
            return new Result(process.exitValue(), output.toString().trim());
        } catch (Exception e) {
            return new Result(-1, "无法调用系统 Git：" + e.getMessage());
        }
    }

    public static boolean supportsFallback(Account account) {
        return account != null && account.isSsh()
                && (account.getPassphrase() == null || account.getPassphrase().isEmpty());
    }

    private static String tokenOf(Account account) {
        if (account == null || account.isGuest() || account.isSsh()) {
            return null;
        }
        String token = account.getPlainSecret();
        if (token == null || token.isEmpty()) {
            token = CryptoUtil.decrypt(account.getSecretEnc());
        }
        return token;
    }
}
