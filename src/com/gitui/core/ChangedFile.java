package com.gitui.core;

/**
 * 提交中变化的文件。
 */
public class ChangedFile {

    public static final String ADD = "新增";
    public static final String MODIFY = "修改";
    public static final String DELETE = "删除";
    public static final String RENAME = "重命名";
    public static final String COPY = "复制";

    private final String path;
    private final String oldPath;
    private final String type;
    private final int additions;
    private final int deletions;

    public ChangedFile(String path, String oldPath, String type, int additions, int deletions) {
        this.path = path;
        this.oldPath = oldPath;
        this.type = type;
        this.additions = additions;
        this.deletions = deletions;
    }

    public String getPath() {
        return path;
    }

    public String getOldPath() {
        return oldPath;
    }

    public String getType() {
        return type;
    }

    public int getAdditions() {
        return additions;
    }

    public int getDeletions() {
        return deletions;
    }

    public String typeCode() {
        if (ADD.equals(type)) {
            return "A";
        }
        if (DELETE.equals(type)) {
            return "D";
        }
        if (RENAME.equals(type)) {
            return "R";
        }
        if (COPY.equals(type)) {
            return "C";
        }
        return "M";
    }
}
