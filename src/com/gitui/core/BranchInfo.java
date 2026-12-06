package com.gitui.core;

/**
 * 分支信息。
 */
public class BranchInfo {

    private final String name;
    private final boolean remote;
    private final boolean current;
    private final String hash;
    private final String subject;

    public BranchInfo(String name, boolean remote, boolean current, String hash, String subject) {
        this.name = name;
        this.remote = remote;
        this.current = current;
        this.hash = hash;
        this.subject = subject;
    }

    public String getName() {
        return name;
    }

    public boolean isRemote() {
        return remote;
    }

    public boolean isCurrent() {
        return current;
    }

    public String getHash() {
        return hash;
    }

    public String getSubject() {
        return subject;
    }

    public String displayName() {
        if (remote) {
            return name.startsWith("origin/") ? name : name;
        }
        return name;
    }
}
