import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;
import com.gitui.ui.MainFrame;
import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;

/** 打开主窗口并弹出新版引导，用 Robot 截屏检查高亮与排版。 */
public final class GuideShot {
    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        Db.init();
        Db.putSetting("guide.done", "true");
        Theme.setAccent(0);
        Ui.applyAccent();

        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        AppContext.setAccount(account);

        File repo = new File("demo/aurora-notes").getAbsoluteFile();
        if (!com.gitui.core.GitService.isRepository(repo)) {
            repo = java.nio.file.Files.createTempDirectory("gitui-guide").toFile();
            com.gitui.core.GitService seed = com.gitui.core.GitService.init(repo, account);
            java.nio.file.Files.write(new File(repo, "README.md").toPath(),
                    "# 我的项目\n\n演示仓库由程序临时创建。\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            seed.stageAll();
            seed.commit("docs: 初始提交", false);
            seed.close();
        }
        AppContext.openRepository(repo, GitService.open(repo, account));

        final MainFrame frame = new MainFrame();
        SwingUtilities.invokeAndWait(() -> {
            frame.setSize(1400, 880);
            frame.setLocation(80, 40);
            frame.setVisible(true);
        });
        Thread.sleep(1200);
        new Thread(() -> {
            try {
                Thread.sleep(600);
                SwingUtilities.invokeLater(frame::showGuide);
            } catch (Exception ignored) {
            }
        }).start();
        Thread.sleep(2400);
        BufferedImage image = new Robot().createScreenCapture(
                new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()));
        ImageIO.write(image, "png", new File("screenshots/00-guide.png"));
        System.out.println("ok");
        System.exit(0);
    }
}
