package com.gitui;

import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.RecentRepoStore;
import com.gitui.ui.MainFrame;
import com.gitui.ui.components.FrameOverlay;

import java.io.File;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 应用会话上下文：当前账号、当前仓库、主窗口与监听器。
 */
public final class AppContext {

    private static Account account;
    private static GitService gitService;
    private static File repoDir;
    private static MainFrame mainFrame;
    private static final List<Runnable> REPO_LISTENERS = new CopyOnWriteArrayList<>();

    private AppContext() {
    }

    public static void setAccount(Account value) {
        account = value;
    }

    public static Account account() {
        return account;
    }

    public static String accountLabel() {
        return account == null ? "未登录" : account.label();
    }

    public static synchronized void openRepository(File dir, GitService service) {
        closeRepositoryQuietly();
        repoDir = dir;
        gitService = service;
        RecentRepoStore.touch(dir.getAbsolutePath(), dir.getName());
        com.gitui.data.SessionStore.rememberRepo(dir);
        notifyRepoChanged();
    }

    public static synchronized void closeRepository() {
        closeRepositoryQuietly();
        repoDir = null;
        gitService = null;
        notifyRepoChanged();
    }

    private static void closeRepositoryQuietly() {
        if (gitService != null) {
            gitService.close();
        }
    }

    public static GitService git() {
        return gitService;
    }

    public static File repoDir() {
        return repoDir;
    }

    public static String repoName() {
        return repoDir == null ? "" : repoDir.getName();
    }

    public static String repoPath() {
        return repoDir == null ? "" : repoDir.getAbsolutePath();
    }

    public static boolean hasRepo() {
        return gitService != null;
    }

    public static void addRepoListener(Runnable listener) {
        REPO_LISTENERS.add(listener);
    }

    private static void notifyRepoChanged() {
        for (Runnable listener : REPO_LISTENERS) {
            listener.run();
        }
    }

    public static void setMainFrame(MainFrame frame) {
        mainFrame = frame;
    }

    public static MainFrame mainFrame() {
        return mainFrame;
    }

    public static void toast(String message, boolean success) {
        if (mainFrame != null) {
            mainFrame.toast(message, success ? FrameOverlay.ToastType.SUCCESS : FrameOverlay.ToastType.ERROR);
        }
    }

    public static void toastInfo(String message) {
        if (mainFrame != null) {
            mainFrame.toast(message, FrameOverlay.ToastType.INFO);
        }
    }

    public static void logout() {
        closeRepository();
        forgetAccount();
        com.gitui.data.SessionStore.clear();
    }

    /** 正常关窗退出：清掉内存里的密钥，但保留会话记录，下次启动仍可免登录。 */
    public static void closeForExit() {
        closeRepository();
        forgetAccount();
    }

    private static void forgetAccount() {
        if (account != null) {
            account.setPlainSecret(null);
            account.setPassphrase(null);
        }
        account = null;
    }
}
