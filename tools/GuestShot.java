import com.gitui.data.Db;
import com.gitui.ui.LoginFrame;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/** 拍摄访客模式下的登录窗口，用于检查排版。 */
public final class GuestShot {
    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        Db.init();
        final LoginFrame[] holder = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new LoginFrame();
            holder[0].setSize(1120, 720);
            holder[0].setLocationRelativeTo(null);
            holder[0].setVisible(true);
        });
        Thread.sleep(900);
        final AbstractButton guest = find(holder[0], "访客模式");
        SwingUtilities.invokeAndWait(guest::doClick);
        Thread.sleep(700);
        BufferedImage image = new BufferedImage(holder[0].getWidth(), holder[0].getHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        holder[0].paint(g);
        g.dispose();
        ImageIO.write(image, "png", new File("screenshots/00-login-guest.png"));
        System.out.println("ok");
        System.exit(0);
    }

    private static AbstractButton find(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof AbstractButton && text.equals(((AbstractButton) c).getText())) {
                return (AbstractButton) c;
            }
            if (c instanceof Container) {
                AbstractButton hit = find((Container) c, text);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }
}
