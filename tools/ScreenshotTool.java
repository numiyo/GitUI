import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;
import com.gitui.data.LogStore;
import com.gitui.ui.LoginFrame;
import com.gitui.ui.MainFrame;
import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * 截图工具：构建演示仓库的各个界面并导出 PNG，供程序说明书使用。
 * 用法：java -cp "out;lib/*" ScreenshotTool <仓库路径> <输出目录>
 */
public final class ScreenshotTool {

    public static void main(String[] args) throws Exception {
        String repoPath = args.length > 0 ? args[0] : "demo/aurora-notes";
        File outDir = new File(args.length > 1 ? args[1] : "screenshots");
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IllegalStateException("无法创建输出目录：" + outDir);
        }

        Ui.setupLookAndFeel();
        Db.init();
        Db.putSetting("guide.done", "true");
        // 与 Main 一致地加载主题、字号与强调色，否则截图和应用里看到的不一样
        int theme = 0;
        try {
            theme = Integer.parseInt(com.gitui.data.Db.getSetting("theme", "0"));
        } catch (NumberFormatException ignored) {
        }
        Theme.setTheme(theme);
        int accent = 0;
        try {
            accent = Integer.parseInt(com.gitui.data.Db.getSetting("accent", "0"));
        } catch (NumberFormatException ignored) {
        }
        Theme.setAccent(accent);
        try {
            Theme.setFontScale(Integer.parseInt(com.gitui.data.Db.getSetting("font.scale", "100")) / 100f);
        } catch (NumberFormatException ignored) {
            Theme.setFontScale(1f);
        }
        Ui.applyAccent();

        captureLogin(outDir);

        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        AppContext.setAccount(account);

        File repo = new File(repoPath).getAbsoluteFile();
        GitService service = GitService.open(repo, account);
        AppContext.openRepository(repo, service);

        LogStore.clear();
        try {
            service.fetch(null);
            service.createTag("v1.0.1");
            service.deleteTag("v1.0.1");
        } catch (Exception error) {
            System.out.println("预热操作失败（可忽略）：" + error.getMessage());
        }

        final MainFrame frame = new MainFrame();
        frame.setSize(1600, 1000);
        SwingUtilities.invokeAndWait(() -> frame.setVisible(true));
        pump(1200);

        capture(frame, outDir, "02-dashboard.png");

        MainFrame.Screen[] order = {
                MainFrame.Screen.QUICK,
                MainFrame.Screen.REPOS,
                MainFrame.Screen.HISTORY,
                MainFrame.Screen.WORKTREE,
                MainFrame.Screen.BRANCHES,
                MainFrame.Screen.REMOTE,
                MainFrame.Screen.README,
                MainFrame.Screen.LOGS,
                MainFrame.Screen.SETTINGS,
        };
        String[] names = {
                "03-quick-upload.png",
                "04-repos.png",
                "05-history.png",
                "06-worktree.png",
                "07-branches.png",
                "08-remote.png",
                "09-readme.png",
                "10-logs.png",
                "11-settings.png",
        };
        for (int i = 0; i < order.length; i++) {
            final MainFrame.Screen screen = order[i];
            SwingUtilities.invokeAndWait(() -> frame.navigate(screen));
            pump(2200);
            capture(frame, outDir, names[i]);
        }

        System.out.println("截图完成：" + outDir.getAbsolutePath());
        SwingUtilities.invokeAndWait(() -> {
            AppContext.closeRepository();
            frame.dispose();
        });
        System.exit(0);
    }

    private static void captureLogin(File outDir) throws Exception {
        final LoginFrame[] holder = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new LoginFrame();
            holder[0].setSize(1120, 720);
            holder[0].setLocationRelativeTo(null);
            holder[0].setVisible(true);
        });
        pump(1400);
        capture(holder[0], outDir, "01-login.png");
        SwingUtilities.invokeAndWait(() -> holder[0].dispose());
        pump(300);
    }

    private static void capture(JFrame frame, File outDir, String name) throws Exception {
        final BufferedImage[] buffer = new BufferedImage[1];
        final int width = frame.getWidth();
        final int height = frame.getHeight();
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            frame.paint(g2);
            g2.dispose();
            buffer[0] = image;
        });
        File target = new File(outDir, name);
        ImageIO.write(buffer[0], "png", target);
        System.out.println("   写出 " + target.getName() + " (" + width + "x" + height + ")");
    }

    private static void pump(long millis) throws Exception {
        long end = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < end) {
            SwingUtilities.invokeAndWait(() -> {
            });
            Thread.sleep(60);
        }
    }
}
