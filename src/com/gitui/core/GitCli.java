package com.gitui.core;

import com.gitui.data.Account;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 系统 Git 命令回退（用于 JSch 不支持的私钥格式，如 ed25519）。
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
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(workTree);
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
            boolean finished = process.waitFor(180, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new Result(-1, "系统 Git 命令超时（180 秒）。");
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
}
