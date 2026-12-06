package com.gitui.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 本地智能助手：完全离线，不依赖任何大模型。
 * 提供两项能力：根据工作区变更生成规范提交说明、整理 Markdown 排版。
 */
public final class SmartAssistant {

    /** 三个反引号，用 Unicode 转义书写以避免模板转义问题。 */
    private static final String TICK = "```";

    private SmartAssistant() {
    }

    /** 根据工作区状态生成符合约定式提交规范的说明。 */
    public static String suggestMessage(GitService git) {
        List<FileStatusInfo> statuses = git.status();
        if (statuses.isEmpty()) {
            return "";
        }
        int added = 0;
        int modified = 0;
        int deleted = 0;
        List<String> scopes = new ArrayList<String>();
        List<String> docs = new ArrayList<String>();
        List<String> others = new ArrayList<String>();
        Set<String> kinds = new LinkedHashSet<String>();

        for (FileStatusInfo info : statuses) {
            String path = info.getPath();
            String lower = path.toLowerCase(Locale.ROOT);
            String label = info.getLabel();
            if (FileStatusInfo.ADDED.equals(label) || FileStatusInfo.UNTRACKED.equals(label)) {
                added++;
                kinds.add("新增");
            } else if (FileStatusInfo.DELETED.equals(label)) {
                deleted++;
                kinds.add("删除");
            } else {
                modified++;
                kinds.add("修改");
            }
            String scope = scopeOf(path);
            if (!scopes.contains(scope) && scopes.size() < 3) {
                scopes.add(scope);
            }
            if (lower.contains("readme") || lower.endsWith(".md")) {
                docs.add(path);
            } else if (others.size() < 4) {
                others.add(path);
            }
        }

        String type;
        if (!docs.isEmpty() && docs.size() == statuses.size()) {
            type = "docs";
        } else if (deleted > 0 && added == 0 && modified == 0) {
            type = "chore";
        } else if (added > 0 && modified == 0) {
            type = "feat";
        } else if (modified > 0 && added == 0 && deleted == 0) {
            type = "fix";
        } else {
            type = "feat";
        }

        String scope = scopes.isEmpty() ? "repo" : join(scopes, ",");
        String summary = type.equals("docs") ? "更新项目文档" : "更新 " + statuses.size() + " 个文件";

        StringBuilder out = new StringBuilder();
        out.append(type).append('(').append(scope).append("): ").append(summary);
        out.append("\n\n");
        for (String kind : kinds) {
            out.append("- ").append(kind).append(' ').append(countByKind(statuses, kind)).append(" 个文件\n");
        }
        for (String path : others) {
            out.append("- ").append(shorten(path)).append('\n');
        }
        if (others.size() < countChanges(statuses)) {
            out.append("- 其余 ").append(countChanges(statuses) - others.size()).append(" 个文件同步更新\n");
        }
        return out.toString().trim();
    }

    private static int countChanges(List<FileStatusInfo> statuses) {
        return statuses.size();
    }

    private static int countByKind(List<FileStatusInfo> statuses, String kind) {
        int count = 0;
        for (FileStatusInfo info : statuses) {
            String label = info.getLabel();
            if ("新增".equals(kind) && (FileStatusInfo.ADDED.equals(label) || FileStatusInfo.UNTRACKED.equals(label))) {
                count++;
            } else if ("删除".equals(kind) && FileStatusInfo.DELETED.equals(label)) {
                count++;
            } else if ("修改".equals(kind) && !FileStatusInfo.ADDED.equals(label)
                    && !FileStatusInfo.UNTRACKED.equals(label) && !FileStatusInfo.DELETED.equals(label)) {
                count++;
            }
        }
        return count;
    }

    private static String scopeOf(String path) {
        String[] parts = path.split("/");
        if (parts.length > 1) {
            return parts[0];
        }
        int dot = path.lastIndexOf('.');
        return dot > 0 ? path.substring(dot + 1) : "repo";
    }

    private static String shorten(String path) {
        return path.length() <= 60 ? path : "…" + path.substring(path.length() - 58);
    }

    private static String join(List<String> values, String separator) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (out.length() > 0) {
                out.append(separator);
            }
            out.append(value);
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ Markdown 排版

    /**
     * 整理 Markdown 排版：标题层级、空行、列表符号、代码块围栏、行尾空格。
     * 只做格式规整，不改写任何文字内容。
     */
    public static String tidy(String markdown) {
        if (markdown == null) {
            return "";
        }
        String[] lines = markdown.replace("\r\n", "\n").replace("\r", "\n").split("\n", -1);
        List<String> out = new ArrayList<String>();
        boolean inFence = false;
        String fenceTag = TICK;

        for (String raw : lines) {
            String line = raw.replaceAll("[ \t]+$", "");
            String trimmed = line.trim();

            String fence = null;
            if (trimmed.startsWith(TICK)) {
                fence = TICK;
            } else if (trimmed.startsWith("~~~")) {
                fence = "~~~";
            }
            if (fence != null) {
                if (!inFence) {
                    inFence = true;
                    fenceTag = fence;
                    appendBlock(out, fence + trimmed.substring(3).trim());
                } else if (trimmed.startsWith(fenceTag)) {
                    inFence = false;
                    appendBlock(out, fenceTag);
                }
                continue;
            }
            if (inFence) {
                out.add(line);
                continue;
            }

            if (trimmed.isEmpty()) {
                if (!out.isEmpty() && !out.get(out.size() - 1).isEmpty()) {
                    out.add("");
                }
                continue;
            }

            if (trimmed.startsWith("#")) {
                int level = 0;
                while (level < trimmed.length() && trimmed.charAt(level) == '#') {
                    level++;
                }
                if (level > 0 && level <= 6) {
                    String text = trimmed.substring(level).trim();
                    if (text.isEmpty()) {
                        continue;
                    }
                    if (!out.isEmpty() && !out.get(out.size() - 1).isEmpty()) {
                        out.add("");
                    }
                    out.add(repeat('#', level) + " " + text);
                    out.add("");
                    continue;
                }
            }

            if (trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
                out.add("- " + trimmed.substring(2).trim());
                continue;
            }
            if (trimmed.matches("^\\d+[.)]\\s+.*")) {
                out.add(trimmed.replaceFirst("[.)]", "."));
                continue;
            }
            if (trimmed.startsWith(">")) {
                out.add("> " + trimmed.substring(1).trim());
                continue;
            }
            out.add(line);
        }

        if (inFence) {
            out.add("~~~");
        }

        StringBuilder text = new StringBuilder();
        for (String line : out) {
            text.append(line).append('\n');
        }
        String result = text.toString().replaceAll("\n{3,}", "\n\n");
        result = result.trim();
        return result.isEmpty() ? "" : result + "\n";
    }

    private static void appendBlock(List<String> out, String line) {
        if (!out.isEmpty() && !out.get(out.size() - 1).isEmpty()) {
            out.add("");
        }
        out.add(line);
    }

    private static String repeat(char c, int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            out.append(c);
        }
        return out.toString();
    }
}
