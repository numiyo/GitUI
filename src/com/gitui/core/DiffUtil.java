package com.gitui.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 基于最长公共子序列（LCS）的文本行差异算法。
 */
public final class DiffUtil {

    public static final int MAX_LINES = 1500;

    public static class DiffLine {
        public static final int CONTEXT = 0;
        public static final int ADD = 1;
        public static final int DELETE = 2;

        public final int type;
        public final String text;
        public final int oldNo;
        public final int newNo;

        DiffLine(int type, String text, int oldNo, int newNo) {
            this.type = type;
            this.text = text;
            this.oldNo = oldNo;
            this.newNo = newNo;
        }
    }

    public static class DiffResult {
        public final List<DiffLine> lines;
        public final int additions;
        public final int deletions;
        public final boolean truncated;

        DiffResult(List<DiffLine> lines, int additions, int deletions, boolean truncated) {
            this.lines = lines;
            this.additions = additions;
            this.deletions = deletions;
            this.truncated = truncated;
        }
    }

    private DiffUtil() {
    }

    public static DiffResult diff(String oldText, String newText) {
        String[] oldLines = splitLines(oldText);
        String[] newLines = splitLines(newText);
        boolean truncated = false;
        if (oldLines.length > MAX_LINES) {
            oldLines = Arrays.copyOf(oldLines, MAX_LINES);
            truncated = true;
        }
        if (newLines.length > MAX_LINES) {
            newLines = Arrays.copyOf(newLines, MAX_LINES);
            truncated = true;
        }

        int n = oldLines.length;
        int m = newLines.length;
        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = oldLines[i].equals(newLines[j])
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }

        List<DiffLine> result = new ArrayList<>();
        int i = 0;
        int j = 0;
        int oldNo = 1;
        int newNo = 1;
        int additions = 0;
        int deletions = 0;
        while (i < n && j < m) {
            if (oldLines[i].equals(newLines[j])) {
                result.add(new DiffLine(DiffLine.CONTEXT, oldLines[i], oldNo++, newNo++));
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                result.add(new DiffLine(DiffLine.DELETE, oldLines[i++], oldNo++, 0));
                deletions++;
            } else {
                result.add(new DiffLine(DiffLine.ADD, newLines[j++], 0, newNo++));
                additions++;
            }
        }
        while (i < n) {
            result.add(new DiffLine(DiffLine.DELETE, oldLines[i++], oldNo++, 0));
            deletions++;
        }
        while (j < m) {
            result.add(new DiffLine(DiffLine.ADD, newLines[j++], 0, newNo++));
            additions++;
        }
        return new DiffResult(result, additions, deletions, truncated);
    }

    public static String[] splitLines(String text) {
        if (text == null || text.isEmpty()) {
            return new String[0];
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.endsWith("\n")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.isEmpty()) {
            return new String[]{""};
        }
        return normalized.split("\n", -1);
    }

    public static boolean looksBinary(byte[] data) {
        if (data == null) {
            return false;
        }
        int limit = Math.min(data.length, 8000);
        for (int i = 0; i < limit; i++) {
            if (data[i] == 0) {
                return true;
            }
        }
        return false;
    }
}
