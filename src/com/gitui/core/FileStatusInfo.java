package com.gitui.core;

/**
 * 工作区文件状态。
 */
public class FileStatusInfo {

    public static final String ADDED = "新增";
    public static final String MODIFIED = "修改";
    public static final String DELETED = "删除";
    public static final String UNTRACKED = "未跟踪";
    public static final String CONFLICT = "冲突";

    private final String path;
    private final String code;
    private final String label;
    private final boolean staged;
    private final boolean conflict;

    public FileStatusInfo(String path, String code, String label, boolean staged, boolean conflict) {
        this.path = path;
        this.code = code;
        this.label = label;
        this.staged = staged;
        this.conflict = conflict;
    }

    public String getPath() {
        return path;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public boolean isStaged() {
        return staged;
    }

    public boolean isConflict() {
        return conflict;
    }

    public String stageLabel() {
        if (conflict) {
            return "冲突";
        }
        return staged ? "已暂存" : "未暂存";
    }
}
