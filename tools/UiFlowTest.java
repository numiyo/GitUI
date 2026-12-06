import com.gitui.AppContext;
import com.gitui.data.Db;
import com.gitui.ui.LoginFrame;
import com.gitui.ui.MainFrame;
import com.gitui.ui.Ui;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 真实流程验证：通过组件树找到「访客模式」与登录按钮并点击，
 * 确认登录窗口能够正确跳转到主窗口，并截图留档。
 */
public final class UiFlowTest {

    public static void main(String[] args) throws Exception {
        Ui.setupLookAndFeel();
        Db.init();
        Db.putSetting("guide.done", "true");

        final LoginFrame[] login = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            login[0] = new LoginFrame();
            login[0].setSize(1120, 720);
            login[0].setLocationRelativeTo(null);
            login[0].setVisible(true);
        });
        pump(1200);
        System.out.println("[1] 登录窗口已显示");

        AbstractButton guest = findButton(login[0], "访客模式");
        if (guest == null) {
            throw new IllegalStateException("未找到「访客模式」切换按钮");
        }
        SwingUtilities.invokeAndWait(guest::doClick);
        pump(700);
        System.out.println("[2] 已切换到访客模式");

        AbstractButton enter = findLoginButton(login[0]);
        if (enter == null) {
            throw new IllegalStateException("未找到登录按钮");
        }
        System.out.println("[3] 登录按钮文案：" + enter.getText());
        SwingUtilities.invokeAndWait(enter::doClick);
        pump(1800);

        MainFrame main = null;
        for (Window window : Window.getWindows()) {
            if (window instanceof MainFrame && window.isShowing()) {
                main = (MainFrame) window;
                break;
            }
        }
        if (main == null) {
            throw new IllegalStateException("登录后未出现主窗口");
        }
        System.out.println("[4] 已进入主窗口：" + main.getTitle());

        final MainFrame frame = main;
        File out = new File("screenshots/11-guest-session.png");
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            frame.paint(g2);
            g2.dispose();
            try {
                ImageIO.write(image, "png", out);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        System.out.println("[5] 会话截图：" + out.getAbsolutePath());

        SwingUtilities.invokeAndWait(() -> {
            AppContext.closeRepository();
            frame.dispose();
        });
        System.out.println("UI FLOW OK");
        System.exit(0);
    }

    private static AbstractButton findButton(Container root, String text) {
        for (AbstractButton button : all(root)) {
            if (button.getText() != null && button.getText().contains(text)) {
                return button;
            }
        }
        return null;
    }

    private static AbstractButton findLoginButton(Container root) {
        for (AbstractButton button : all(root)) {
            String text = button.getText();
            if (text != null && (text.contains("登录 GitUI") || text.contains("访客模式进入"))) {
                return button;
            }
        }
        return null;
    }

    private static List<AbstractButton> all(Container root) {
        List<AbstractButton> result = new ArrayList<AbstractButton>();
        collect(root, result);
        return result;
    }

    private static void collect(Component component, List<AbstractButton> out) {
        if (component instanceof AbstractButton) {
            out.add((AbstractButton) component);
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                collect(child, out);
            }
        }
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
