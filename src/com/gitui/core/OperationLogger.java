package com.gitui.core;

import com.gitui.AppContext;
import com.gitui.data.LogEntry;
import com.gitui.data.LogStore;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.SwingUtilities;

/**
 * 操作日志：同时写入 H2 数据库与 logs/operations.log 文件。
 */
public final class OperationLogger {

    private static final Object FILE_LOCK = new Object();
    private static final SimpleDateFormat FILE_TIME = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static final File LOG_FILE = new File("logs/operations.log");
    private static volatile String fileError;

    private OperationLogger() {
    }

    public static void record(String action, String detail, boolean success, long durationMs) {
        String account = AppContext.accountLabel();
        String repo = AppContext.hasRepo() ? AppContext.repoPath() : "";
        LogEntry entry = new LogEntry();
        Date now = new Date();
        entry.setTime(now);
        entry.setAccount(account);
        entry.setRepo(repo);
        entry.setAction(action);
        entry.setDetail(redactSensitive(detail));
        entry.setSuccess(success);
        entry.setDurationMs(durationMs);
        LogStore.insert(entry);
        appendFile(entry);
    }

    public static void event(String action, String detail) {
        record(action, detail, true, 0);
    }

    private static void appendFile(LogEntry entry) {
        synchronized (FILE_LOCK) {
            try {
                File parent = LOG_FILE.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                String line = FILE_TIME.format(entry.getTime())
                        + " | " + (entry.isSuccess() ? " OK " : "FAIL")
                        + " | " + zero(entry.getDurationMs()) + "ms"
                        + " | " + safe(entry.getAccount())
                        + " | " + safe(entry.getAction())
                        + " | " + safe(entry.getDetail())
                        + " | " + safe(entry.getRepo())
                        + System.lineSeparator();
                try (FileWriter writer = new FileWriter(LOG_FILE, true)) {
                    writer.write(line);
                }
                fileError = null;
            } catch (Exception error) {
                boolean firstFailure = fileError == null;
                fileError = error.getMessage() == null ? error.toString() : error.getMessage();
                if (firstFailure) {
                    SwingUtilities.invokeLater(() -> AppContext.toast(
                            "操作日志文件写入失败，请检查 logs 目录权限或磁盘空间。", false));
                }
            }
        }
    }

    public static String fileError() {
        return fileError;
    }

    public static File logFile() {
        return LOG_FILE;
    }

    private static String safe(String value) {
        return value == null ? "" : redactSensitive(value).replace('\n', ' ').replace('\r', ' ');
    }

    /** Prevent credentials embedded in URLs, query strings, and common auth headers reaching logs. */
    public static String redactSensitive(String value) {
        if (value == null || value.isEmpty()) return "";
        String cleaned = value.replaceAll("(?i)(https?://)[^/@\\s]+:[^/@\\s]+@", "$1[REDACTED]@");
        cleaned = cleaned.replaceAll("(?i)(access_token|token|password|passwd|authorization)(\\s*[=:]\\s*|%3D)[^&\\s]+", "$1=[REDACTED]");
        cleaned = cleaned.replaceAll("(?i)(Bearer\\s+|token\\s+)[A-Za-z0-9._~+/=-]+", "$1[REDACTED]");
        return cleaned;
    }

    private static String zero(long value) {
        return value <= 0 ? "-" : String.valueOf(value);
    }
}
