import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.Db;
import com.gitui.ui.MainFrame;
import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** 打开一个「Gitee 账号 + GitHub 远程」的仓库，截取顶栏提醒。 */
public final class MismatchShot {
    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        try {
            Db.init();
        } catch (Exception ignored) {
            System.out.println("(数据库被占用，继续)");
        }
        Theme.setAccent(0);
        Ui.applyAccent();

        Account account = new Account();
        account.setPlatform("Gitee");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        account.setPlainSecret("dummy");
        AppContext.setAccount(account);

        File dir = Files.createTempDirectory("mismatch").toFile();
        GitService git = GitService.init(dir, account);
        Files.write(new File(dir, "README.md").toPath(), "# demo\n".getBytes(StandardCharsets.UTF_8));
        git.stageAll();
        git.commit("docs: demo", false);
        git.setRemoteUrl("https://github.com/numiyo/Hotel-Management-System-C-Cpp-version.git");
        AppContext.openRepository(dir, git);

        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame();
            holder[0].setSize(1400, 880);
            holder[0].setLocation(80, 40);
            holder[0].setVisible(true);
        });
        Thread.sleep(500);
        SwingUtilities.invokeAndWait(holder[0]::refreshRepoChrome);
        Thread.sleep(1200);
        BufferedImage image = new BufferedImage(1400, 880, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        SwingUtilities.invokeAndWait(() -> holder[0].paint(g));
        g.dispose();
        ImageIO.write(image, "png", new File("screenshots/00-mismatch.png"));
        System.out.println("ok");
        System.exit(0);
    }
}
