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

/** 用深色主题（炫酷黑）截一张仪表盘，检查配色是否成对。 */
public final class ThemeShot {
    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        try {
            Db.init();
        } catch (Exception ignored) {
        }
        Theme.setTheme(1);
        Theme.setAccent(0);
        Ui.applyAccent();

        Account account = new Account();
        account.setPlatform("GitHub");
        account.setUsername("numiyo");
        account.setAuthType(Account.AUTH_TOKEN);
        AppContext.setAccount(account);

        File dir = Files.createTempDirectory("darkshot").toFile();
        GitService git = GitService.init(dir, account);
        Files.write(new File(dir, "README.md").toPath(), "# 深色主题\n".getBytes(StandardCharsets.UTF_8));
        git.stageAll();
        git.commit("docs: 深色主题检查", false);
        AppContext.openRepository(dir, git);

        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame();
            holder[0].setSize(1400, 880);
            holder[0].setLocation(40, 30);
            holder[0].setVisible(true);
        });
        Thread.sleep(1400);
        BufferedImage image = new BufferedImage(1400, 880, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        SwingUtilities.invokeAndWait(() -> holder[0].paint(g));
        g.dispose();
        ImageIO.write(image, "png", new File("screenshots/dark-dashboard.png"));
        System.out.println("ok");
        System.exit(0);
    }
}
