package com.gitui;

import com.gitui.data.Db;
import com.gitui.ui.LoginFrame;
import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * GitUI 启动入口。
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> error.printStackTrace());
        SwingUtilities.invokeLater(() -> {
            try {
                Ui.setupLookAndFeel();
                Db.init();
                int theme = 0;
                try {
                    theme = Integer.parseInt(Db.getSetting("theme", "0"));
                } catch (NumberFormatException ignored) {
                }
                Theme.setTheme(theme);
                try {
                    Theme.setFontScale(Integer.parseInt(Db.getSetting("font.scale", "100")) / 100f);
                } catch (NumberFormatException ignored) {
                    Theme.setFontScale(1f);
                }
                Ui.applyAccent();
                if (restoreSession()) {
                    return;
                }
                new LoginFrame().setVisible(true);
            } catch (Throwable error) {
                error.printStackTrace();
                JOptionPane.showMessageDialog(null, "GitUI 启动失败：\n" + error.getMessage(),
                        "启动错误", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    /** 上次未主动退出时，直接用已加密保存的凭据恢复工作台。 */
    private static boolean restoreSession() {
        try {
            com.gitui.data.Account account = com.gitui.data.SessionStore.restore();
            if (account == null) {
                return false;
            }
            com.gitui.AppContext.setAccount(account);
            com.gitui.ui.MainFrame frame = new com.gitui.ui.MainFrame();
            java.io.File repo = com.gitui.data.SessionStore.lastRepo();
            if (repo != null && repo.isDirectory()) {
                com.gitui.AppContext.openRepository(repo,
                        com.gitui.core.GitService.open(repo, account));
                frame.refreshRepoChrome();
            }
            frame.setVisible(true);
            return true;
        } catch (Throwable error) {
            com.gitui.data.SessionStore.clear();
            return false;
        }
    }
}
