package com.gitui.ui;

import com.gitui.AppContext;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统一的后台任务入口：SwingWorker 执行 + 状态栏任务提示 + EDT 回调。
 */
public final class TaskRunner {

    private static final Set<String> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Set<SwingWorker<?, ?>> WORKERS = ConcurrentHashMap.newKeySet();

    public interface Work<T> {
        T run() throws Exception;
    }

    public interface Done<T> {
        void done(T value);
    }

    public interface Fail {
        void fail(Exception error);
    }

    private TaskRunner() {
    }

    public static <T> void run(String label, Component parent, Work<T> work, Done<T> done) {
        run(label, parent, work, done, null);
    }

    public static <T> void run(final String label, final Component parent, final Work<T> work,
                               final Done<T> done, final Fail fail) {
        String scope = AppContext.repoPath();
        if (scope == null || scope.trim().isEmpty()) {
            scope = "panel:" + System.identityHashCode(parent);
        }
        runScoped(label, parent, scope, work, done, fail);
    }

    public static <T> void runScoped(final String label, final Component parent, final String scope,
                                     final Work<T> work, final Done<T> done) {
        runScoped(label, parent, scope, work, done, null);
    }

    public static <T> void runScoped(final String label, final Component parent, final String scope,
                                     final Work<T> work, final Done<T> done, final Fail fail) {
        final String displayLabel = label == null ? "后台任务" : label;
        final String taskKey = displayLabel + "\u0000" + (scope == null ? "" : scope.trim());
        if (!ACTIVE.add(taskKey)) {
            AppContext.toastInfo(displayLabel + "正在进行，请稍候完成。");
            return;
        }
        final MainFrame frame = AppContext.mainFrame();
        final AtomicBoolean started = new AtomicBoolean(false);
        if (frame != null) {
            frame.beginTask(displayLabel);
        }
        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                started.set(true);
                try {
                    return work.run();
                } finally {
                    ACTIVE.remove(taskKey);
                }
            }

            @Override
            protected void done() {
                if (frame != null) {
                    frame.endTask();
                }
                WORKERS.remove(this);
                if (!started.get()) ACTIVE.remove(taskKey);
                try {
                    T value = get();
                    if (done != null) {
                        try {
                            done.done(value);
                        } catch (RuntimeException ex) {
                            showFailure(ex);
                        }
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (CancellationException ignored) {
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    Exception error = cause instanceof Exception ? (Exception) cause : new Exception(cause);
                    if (fail != null) {
                        try {
                            fail.fail(error);
                        } catch (RuntimeException callbackError) {
                            showFailure(callbackError);
                        }
                    } else {
                        showFailure(error);
                    }
                }
            }

            private void showFailure(Exception error) {
                String message = error.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = error.toString();
                }
                Ui.error(parent, "操作失败", message);
            }
        };
        WORKERS.add(worker);
        worker.execute();
    }

    /** Requests interruption of running background tasks; Git/network calls may finish their current step first. */
    public static void cancelAll() {
        for (SwingWorker<?, ?> worker : WORKERS) {
            worker.cancel(true);
        }
    }
}
