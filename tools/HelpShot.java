import com.gitui.data.Db;
import com.gitui.ui.HelpDialog;
import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;

/** 打开凭据教程并截屏，检查排版。 */
public final class HelpShot {
    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        try {
            Db.init();
        } catch (Exception ignored) {
            System.out.println("(数据库被主程序占用，继续截图)");
        }
        Theme.setAccent(0);
        Ui.applyAccent();
        final JFrame owner = new JFrame();
        SwingUtilities.invokeAndWait(() -> {
            owner.setSize(400, 300);
            owner.setLocation(200, 200);
            owner.setVisible(true);
        });
        new Thread(() -> {
            try {
                Thread.sleep(400);
                SwingUtilities.invokeLater(() -> HelpDialog.show(owner, args.length > 0 ? Integer.parseInt(args[0]) : 0));
            } catch (Exception ignored) {
            }
        }).start();
        Thread.sleep(1800);
        java.awt.Window[] windows = java.awt.Window.getWindows();
        Rectangle area = null;
        for (java.awt.Window window : windows) {
            if (window instanceof javax.swing.JDialog && window.isVisible()) {
                area = window.getBounds();
            }
        }
        if (area == null) {
            area = new Rectangle(100, 90, 600, 520);
        }
        BufferedImage image = new Robot().createScreenCapture(area);
        ImageIO.write(image, "png", new File("screenshots/00-help.png"));
        System.out.println("ok");
        System.exit(0);
    }
}
