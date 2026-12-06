package com.gitui.ui.components;

import com.gitui.AppContext;
import com.gitui.ui.MainFrame;
import org.eclipse.jgit.lib.ProgressMonitor;

/**
 * 将 JGit 传输进度转发到主窗口状态栏。
 */
public class UiProgressMonitor implements ProgressMonitor {

    private final MainFrame frame;

    public UiProgressMonitor() {
        this.frame = AppContext.mainFrame();
    }

    @Override
    public void start(int totalTasks) {
    }

    @Override
    public void beginTask(String title, int totalWork) {
        if (frame != null && title != null && !title.trim().isEmpty()) {
            frame.beginTask(title);
        }
    }

    @Override
    public void update(int completed) {
    }

    @Override
    public void endTask() {
        if (frame != null) {
            frame.endTask();
        }
    }

    @Override
    public boolean isCancelled() {
        return Thread.currentThread().isInterrupted();
    }
}
