package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.data.Account;
import com.gitui.data.AccountStore;
import com.gitui.data.CryptoUtil;
import com.gitui.ui.components.BackgroundPanel;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.IconBadge;
import com.gitui.ui.components.LogoMark;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;
import com.gitui.ui.components.WindowButton;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * 登录窗口：支持访问令牌、SSH 私钥与本地访客三种方式。
 */
public class LoginFrame extends JFrame {

    private final SegmentedControl segmented = new SegmentedControl(
            new String[]{"访问令牌", "SSH 私钥", "访客模式"});
    private final CardLayout formCards = new CardLayout();
    private final JPanel formHost = new JPanel(formCards);
    private final JLabel errorLabel = Ui.label("", 11, Font.PLAIN, Theme.DANGER);
    private final JLabel prefillLabel = Ui.label("", 10, Font.PLAIN, Theme.INFO);
    private final PillButton loginButton = new PillButton("登录 GitUI",
            VectorIcons.Kind.KEY, PillButton.Style.PRIMARY);

    private JComboBox<String> tokenPlatform;
    private JTextField tokenUser;
    private JPasswordField tokenSecret;

    private JComboBox<String> sshPlatform;
    private JTextField sshUser;
    private JTextField sshKey;
    private JPasswordField sshPass;

    private int modeIndex;

    public LoginFrame() {
        super("GitUI · 登录");
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1060, Math.max(940, screen.width - 120)),
                Math.min(690, Math.max(620, screen.height - 110)));
        setMinimumSize(new Dimension(940, 620));
        setLocationRelativeTo(null);
        setIconImage(MainFrame.buildAppIcon());

        buildUi();
        segmented.setOnChange(this::switchMode);
        switchMode(0);
        prefillLastAccount();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dispose();
                System.exit(0);
            }
        });
        getRootPane().setDefaultButton(loginButton);
    }

    private void buildUi() {
        BackgroundPanel root = new BackgroundPanel(new BorderLayout());
        setContentPane(root);
        root.add(buildTitleStrip(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(buildHero(), BorderLayout.CENTER);
        body.add(buildLoginColumn(), BorderLayout.EAST);
        root.add(body, BorderLayout.CENTER);
    }

    private JPanel buildTitleStrip() {
        JPanel strip = new JPanel(new BorderLayout());
        strip.setOpaque(false);
        strip.setPreferredSize(new Dimension(0, 48));
        strip.setBorder(BorderFactory.createEmptyBorder(10, 18, 4, 8));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));
        brand.add(new LogoMark(24));
        brand.add(Box.createHorizontalStrut(9));
        JLabel name = Ui.label("GitUI", 13, Font.BOLD, Theme.TEXT);
        brand.add(name);
        brand.add(Box.createHorizontalStrut(8));
        brand.add(Ui.muted("· 账号登录"));
        strip.add(brand, BorderLayout.WEST);

        JPanel windows = new JPanel();
        windows.setOpaque(false);
        windows.setLayout(new BoxLayout(windows, BoxLayout.X_AXIS));
        WindowButton min = new WindowButton(VectorIcons.Kind.MINIMIZE, false);
        WindowButton close = new WindowButton(VectorIcons.Kind.CLOSE, true);
        min.addActionListener(e -> setState(JFrame.ICONIFIED));
        close.addActionListener(e -> {
            dispose();
            System.exit(0);
        });
        windows.add(min);
        windows.add(Box.createHorizontalStrut(2));
        windows.add(close);
        strip.add(windows, BorderLayout.EAST);

        DragHandler drag = new DragHandler();
        installDrag(strip, drag);
        return strip;
    }

    private JPanel buildHero() {
        JPanel hero = new JPanel(new GridBagLayout()) {
            private java.awt.image.BufferedImage art = loadHeroArt();

            private java.awt.image.BufferedImage loadHeroArt() {
                try {
                    java.io.File file = new java.io.File("assets/login-hero.png");
                    if (file.isFile()) {
                        return javax.imageio.ImageIO.read(file);
                    }
                } catch (Exception ignored) {
                }
                return null;
            }

            @Override
            protected void paintComponent(Graphics g) {
                int w = getWidth();
                int h = getHeight();
                if (art != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    double scale = Math.max(w / (double) art.getWidth(), h / (double) art.getHeight());
                    int dw = (int) (art.getWidth() * scale);
                    int dh = (int) (art.getHeight() * scale);
                    g2.drawImage(art, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                    Color overlayTop = Theme.themeIndex == 1 ? new Color(0, 0, 0, 90)
                            : Theme.themeIndex == 2 ? new Color(0xF4, 0xF8, 0xF5, 100)
                            : new Color(0xD7, 0xEF, 0xE7, 80);
                    Color overlayBottom = Theme.themeIndex == 1 ? new Color(0, 0, 0, 150)
                            : Theme.themeIndex == 2 ? new Color(0xE9, 0xEF, 0xEB, 165)
                            : new Color(0xF5, 0xE8, 0xB8, 170);
                    g2.setPaint(new java.awt.GradientPaint(0, 0, overlayTop, 0, h, overlayBottom));
                    g2.fillRect(0, 0, w, h);
                    Color side = Theme.themeIndex == 1 ? new Color(6, 10, 22, 220)
                            : Theme.themeIndex == 2 ? new Color(0xF4, 0xF8, 0xF5, 220)
                            : new Color(0xD8, 0xF0, 0xE8, 220);
                    g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(side.getRed(), side.getGreen(), side.getBlue(), 20),
                            w, 0, side));
                    g2.fillRect(0, 0, w, h);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        hero.setOpaque(false);
        hero.setBorder(BorderFactory.createEmptyBorder(56, 72, 56, 40));

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        box.add(Box.createVerticalStrut(4));

        JPanel markRow = new JPanel();
        markRow.setOpaque(false);
        markRow.setLayout(new BoxLayout(markRow, BoxLayout.X_AXIS));
        LogoMark mark = new LogoMark(58);
        markRow.add(mark);
        markRow.add(Box.createHorizontalStrut(16));
        JPanel markText = new JPanel();
        markText.setOpaque(false);
        markText.setLayout(new BoxLayout(markText, BoxLayout.Y_AXIS));
        JLabel big = Ui.title("GitUI", 36);
        big.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tag = Ui.label("把 Git 变成看得见的操作", 14, Font.PLAIN, Theme.ACCENT);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);
        markText.add(big);
        markText.add(Box.createVerticalStrut(2));
        markText.add(tag);
        markRow.add(markText);
        markRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(markRow);
        box.add(Box.createVerticalStrut(22));

        JLabel desc = Ui.label("<html><div style='width:390px;line-height:1.65'>"
                + "面向 Git 学习与项目演示的桌面客户端：可视化提交历史、分支拓扑与工作区状态，"
                + "一键克隆、拉取与推送 GitHub / Gitee 仓库。</div></html>",
                13, Font.PLAIN, Theme.SUBTEXT);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(desc);
        box.add(Box.createVerticalStrut(26));

        box.add(feature(VectorIcons.Kind.HISTORY, "可视化版本历史",
                "提交图谱、文件差异对比与版本回退，所有操作所见即所得。"));
        box.add(Box.createVerticalStrut(16));
        box.add(feature(VectorIcons.Kind.SYNC, "远程仓库同步",
                "GitHub / Gitee 克隆、拉取与推送，多线程执行并实时反馈进度。"));
        box.add(Box.createVerticalStrut(16));
        box.add(feature(VectorIcons.Kind.LOCK, "本地凭据保险箱",
                "访问令牌与私钥口令经 AES-GCM 加密，保存在本地 H2 数据库。"));

        box.add(Box.createVerticalStrut(26));
        JLabel footer = Ui.muted("提交 · 分支 · 合并 · 回退 · 标签 · 远程同步，一站式 Git 工作台");
        footer.setFont(Theme.font(11));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(footer);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        hero.add(box, c);
        return hero;
    }

    private JPanel heroChip() {
        JPanel chip = new JPanel();
        chip.setOpaque(false);
        chip.setLayout(new BoxLayout(chip, BoxLayout.X_AXIS));
        chip.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        chip.add(new JLabel(VectorIcons.icon(VectorIcons.Kind.STAR, 12, Theme.ACCENT)));
        chip.add(Box.createHorizontalStrut(7));
        chip.add(Ui.label("JAVA SWING · 桌面应用", 10, Font.BOLD, Theme.SUBTEXT));
        return new JPanel() {
            {
                setOpaque(false);
                setLayout(new BorderLayout());
                add(chip, BorderLayout.CENTER);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.setColor(new Color(255, 255, 255, 34));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
    }

    private JPanel feature(VectorIcons.Kind kind, String title, String desc) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        IconBadge badge = new IconBadge(kind, 36);
        badge.setAlignmentY(Component.TOP_ALIGNMENT);
        row.add(badge);
        row.add(Box.createHorizontalStrut(13));
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel t = Ui.label(title, 13, Font.BOLD, Theme.TEXT);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel d = Ui.label("<html><div style='width:344px'>" + Ui.escape(desc) + "</div></html>",
                11, Font.PLAIN, Theme.MUTED);
        d.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(t);
        texts.add(Box.createVerticalStrut(3));
        texts.add(d);
        row.add(texts);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private JPanel buildLoginColumn() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(6, 0, 24, 56));

        GlassPanel card = new GlassPanel();
        card.radius(22).tint(26);
        card.setBorder(BorderFactory.createEmptyBorder(26, 26, 22, 26));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = Ui.title("登录工作台", 21);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = Ui.sub("使用托管平台令牌或 SSH 私钥连接远程仓库");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(5));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(18));
        content.add(segmented);
        content.add(Box.createVerticalStrut(8));

        prefillLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        prefillLabel.setVisible(false);
        content.add(prefillLabel);
        content.add(Box.createVerticalStrut(12));

        formHost.setOpaque(false);
        formHost.setAlignmentX(Component.LEFT_ALIGNMENT);
        formHost.add(buildTokenForm(), "m0");
        formHost.add(buildSshForm(), "m1");
        formHost.add(buildGuestForm(), "m2");
        content.add(formHost);
        content.add(Box.createVerticalGlue());

        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setText(" ");
        errorLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        content.add(Box.createVerticalStrut(8));
        content.add(errorLabel);
        content.add(Box.createVerticalStrut(8));

        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> handleLogin());
        // 回车直接登录，Esc 关闭窗口
        getRootPane().setDefaultButton(loginButton);
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "gitui-close");
        getRootPane().getActionMap().put("gitui-close", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        content.add(loginButton);
        content.add(Box.createVerticalStrut(12));

        JLabel vault = Ui.label("凭据仅保存在本机 · AES-GCM 加密 · SHA-256 加盐校验",
                10, Font.PLAIN, Theme.MUTED);
        vault.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(vault);

        card.add(content, BorderLayout.CENTER);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.CENTER);
        holder.setPreferredSize(new Dimension(392, 640));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        wrap.add(holder, c);
        return wrap;
    }

    private JPanel helpRow() {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(link("如何生成访问令牌？", 0));
        row.add(Box.createHorizontalStrut(14));
        row.add(link("如何生成 SSH 公钥？", 1));
        row.add(Box.createHorizontalGlue());
        return row;
    }

    private JLabel link(String text, int tab) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(11));
        label.setForeground(Theme.ACCENT);
        label.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        label.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                HelpDialog.show(LoginFrame.this, tab);
            }

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                label.setForeground(Theme.ACCENT_DEEP);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                label.setForeground(Theme.ACCENT);
            }
        });
        return label;
    }

    private JPanel buildTokenForm() {
        JPanel form = formColumn();
        tokenPlatform = Ui.comboBox(new String[]{"GitHub", "Gitee"});
        tokenUser = Ui.textField("GitHub / Gitee 用户名");
        tokenSecret = Ui.passwordField("Personal Access Token");

        form.add(fieldLabel("托管平台"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(tokenPlatform));
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("用户名"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(tokenUser));
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("访问令牌（也可直接粘贴私钥）"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(tokenSecret));
        form.add(Box.createVerticalStrut(9));
        form.add(hint("在 GitHub「Settings → Developer settings」或 Gitee"
                + "「设置 → 私人令牌」生成 Token，勾选 repo / projects 权限。"
                + "粘贴以 -----BEGIN 开头的私钥时会自动改为 SSH 认证。"));
        form.add(Box.createVerticalStrut(6));
        form.add(helpRow());
        return form;
    }

    private JPanel buildSshForm() {
        JPanel form = formColumn();
        sshPlatform = Ui.comboBox(new String[]{"GitHub", "Gitee"});
        sshUser = Ui.textField("平台用户名（用于区分本地账号）");
        sshKey = Ui.textField("私钥文件路径，例如 ~/.ssh/id_rsa");
        sshPass = Ui.passwordField("私钥口令（可选）");

        form.add(fieldLabel("托管平台"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(sshPlatform));
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("用户名"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(sshUser));
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("SSH 私钥"));
        form.add(Box.createVerticalStrut(5));
        form.add(buildKeyRow());
        form.add(Box.createVerticalStrut(12));
        form.add(fieldLabel("私钥口令（可选）"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(sshPass));
        form.add(Box.createVerticalStrut(9));
        form.add(hint("支持 RSA / ECDSA 私钥；Ed25519 不受 JGit 支持时"
                + "将自动回退调用系统 git。密码留空表示私钥无口令。"));
        return form;
    }

    private JPanel buildKeyRow() {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        row.add(sshKey, BorderLayout.CENTER);
        PillButton browse = new PillButton("浏览", VectorIcons.Kind.FOLDER, PillButton.Style.SOFT);
        browse.addActionListener(e -> chooseKey());
        row.add(browse, BorderLayout.EAST);
        return row;
    }

    private JPanel buildGuestForm() {
        JPanel form = formColumn();
        form.add(Box.createVerticalStrut(6));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.X_AXIS));
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(new IconBadge(VectorIcons.Kind.USER, 30));
        head.add(Box.createHorizontalStrut(10));
        JLabel title = Ui.strong("本地访客模式");
        title.setFont(Theme.font(14));
        head.add(title);
        head.add(Box.createHorizontalGlue());
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        form.add(head);
        form.add(Box.createVerticalStrut(12));

        JLabel desc = Ui.label("<html><div style='width:300px'>无需账号即可使用全部本地 Git 功能："
                + "初始化仓库、提交、分支与版本回退。推送远程仓库时会提示配置凭据。</div></html>",
                11, Font.PLAIN, Theme.SUBTEXT);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(desc);
        form.add(Box.createVerticalStrut(10));
        form.add(hint("账号数据不会写入数据库，退出后不留痕迹。"));
        form.add(Box.createVerticalGlue());
        return form;
    }

    private JPanel formColumn() {
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        return form;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = Ui.muted(text);
        label.setFont(Theme.font(11));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JComponent field(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        // BoxLayout 会在空间不足时压缩控件；锁死高度避免输入框被压扁一半
        Dimension size = new Dimension(Integer.MAX_VALUE, 34);
        component.setMinimumSize(new Dimension(60, 34));
        component.setPreferredSize(new Dimension(240, 34));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        return component;
    }

    private JLabel hint(String text) {
        JLabel label = Ui.label("<html><div style='width:318px;line-height:1.5'>"
                + Ui.escape(text) + "</div></html>", 10, Font.PLAIN, Theme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void chooseKey() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择 SSH 私钥文件");
        File sshDir = new File(System.getProperty("user.home"), ".ssh");
        if (sshDir.isDirectory()) {
            chooser.setCurrentDirectory(sshDir);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            sshKey.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void switchMode(int index) {
        modeIndex = index;
        formCards.show(formHost, "m" + index);
        // CardLayout 的 preferred 取所有卡片的最大值，会让短表单留出大片空白，
        // 这里按当前卡片重新设定高度，三种模式各自贴合内容。
        java.awt.Component current = formHost.getComponent(index);
        if (current != null) {
            formHost.setPreferredSize(current.getPreferredSize());
        }
        boolean guest = index == 2;
        prefillLabel.setVisible(!guest);
        loginButton.setText(guest ? "以访客模式进入" : "登录 GitUI");
        loginButton.setIcon(VectorIcons.icon(guest ? VectorIcons.Kind.USER : VectorIcons.Kind.KEY,
                15, Color.WHITE));
        errorLabel.setText(" ");
        formHost.revalidate();
        formHost.repaint();
    }

    private void handleLogin() {
        errorLabel.setText(" ");
        try {
            if (modeIndex == 2) {
                loginAsGuest();
            } else if (modeIndex == 0) {
                loginWithToken();
            } else {
                loginWithSsh();
            }
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "登录失败，请检查输入。" : ex.getMessage();
            showError(message);
        }
    }

    private void loginWithToken() {
        String platform = String.valueOf(tokenPlatform.getSelectedItem());
        String username = tokenUser.getText().trim();
        String secret = new String(tokenSecret.getPassword()).trim();
        if (username.isEmpty()) {
            showError("请输入平台用户名。");
            tokenUser.requestFocusInWindow();
            return;
        }
        if (secret.isEmpty()) {
            showError("请输入访问令牌，或直接粘贴私钥内容。");
            tokenSecret.requestFocusInWindow();
            return;
        }
        if (looksLikePrivateKey(secret)) {
            loginWithPastedKey(platform, username, secret);
            return;
        }
        if (!looksLikeToken(secret) && !confirmPassword(secret)) {
            return;
        }
        Account candidate = new Account();
        candidate.setPlatform(platform);
        candidate.setUsername(username);
        candidate.setAuthType(Account.AUTH_TOKEN);
        candidate.setPlainSecret(secret);
        String problem = com.gitui.core.CredentialProbe.check(candidate);
        if (problem != null) {
            showError(problem);
            tokenSecret.requestFocusInWindow();
            return;
        }
        Account existing = AccountStore.findBy(platform, username);
        if (existing != null) {
            // 令牌可能已轮换，也可能此前存的是密码：以本次输入为准覆盖保存。
            // 令牌是否有效由远程服务端在推送时判断，本地不做拦截。
            existing.setAuthType(Account.AUTH_TOKEN);
            existing.setSecretEnc(CryptoUtil.encrypt(secret));
            existing.setSecretHash(CryptoUtil.hashSecret(secret));
            existing.setSshKeyPath(null);
            existing.setPlainSecret(secret);
            existing.setPassphrase("");
            if (existing.getId() > 0) {
                AccountStore.update(existing);
            }
            enterApp(existing);
            return;
        }
        Account account = new Account();
        account.setPlatform(platform);
        account.setUsername(username);
        account.setAuthType(Account.AUTH_TOKEN);
        account.setSecretEnc(CryptoUtil.encrypt(secret));
        account.setSecretHash(CryptoUtil.hashSecret(secret));
        account.setPlainSecret(secret);
        AccountStore.insert(account);
        enterApp(account);
    }

    private static boolean looksLikePrivateKey(String secret) {
        return secret.contains("-----BEGIN") && secret.contains("PRIVATE KEY");
    }

    private static boolean looksLikeToken(String secret) {
        String value = secret.trim();
        if (value.startsWith("ghp_") || value.startsWith("gho_") || value.startsWith("ghu_")
                || value.startsWith("github_pat_") || value.startsWith("glpat-")) {
            return true;
        }
        // Gitee 等平台的令牌是一串无空格的长随机字符
        return value.length() >= 24 && !value.contains(" ")
                && !value.contains("\n") && !value.contains("\t");
    }

    private boolean confirmPassword(String secret) {
        Object[] options = {"改用 SSH 私钥", "仍然保存为令牌", "取消"};
        int choice = javax.swing.JOptionPane.showOptionDialog(this,
                "检测到这段内容更像账号密码，而 GitHub / Gitee 已不支持用密码推送。\n"
                        + "建议在网站生成访问令牌（Personal Access Token）后粘贴到这里。\n\n"
                        + "要继续把它保存为令牌吗？",
                "这可能是密码而非令牌",
                javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);
        if (choice == 0) {
            segmented.select(1);
            showError("已切换到 SSH 私钥登录，请选择私钥文件。");
            return false;
        }
        return choice == 1;
    }

    /** 用户直接把私钥文本粘进令牌框：落盘为私钥文件并改用 SSH 认证。 */
    private void loginWithPastedKey(String platform, String username, String keyText) {
        try {
            File dir = new File("data/keys");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IllegalStateException("无法创建私钥目录：" + dir.getAbsolutePath());
            }
            restrictPrivatePath(dir.toPath(), true);
            File key = new File(dir, java.util.UUID.randomUUID().toString() + ".pem");
            Files.write(key.toPath(), keyText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            restrictPrivatePath(key.toPath(), false);
            Account account = AccountStore.findBy(platform, username);
            File previousKey = account == null || account.getSshKeyPath() == null
                    ? null : new File(account.getSshKeyPath());
            if (account == null) {
                account = new Account();
                account.setPlatform(platform);
                account.setUsername(username);
            }
            account.setAuthType(Account.AUTH_SSH);
            account.setSshKeyPath(key.getAbsolutePath());
            account.setSecretEnc(null);
            account.setSecretHash(null);
            account.setPlainSecret(null);
            account.setPassphrase("");
            if (account.getId() > 0) {
                AccountStore.update(account);
            } else {
                AccountStore.insert(account);
            }
            if (previousKey != null && !previousKey.equals(key)
                    && previousKey.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator)) {
                try {
                    Files.deleteIfExists(previousKey.toPath());
                } catch (Exception cleanupError) {
                    showError("新凭据已保存，但旧私钥未能删除，请手动检查 data/keys 目录。");
                }
            }
            enterApp(account);
        } catch (Exception e) {
            showError("保存私钥失败：" + e.getMessage());
        }
    }

    private static void restrictPrivatePath(Path path, boolean directory) throws Exception {
        try {
            Set<PosixFilePermission> permissions = directory
                    ? EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE)
                    : EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, permissions);
        } catch (UnsupportedOperationException unsupported) {
            File file = path.toFile();
            boolean restricted = file.setReadable(false, false) & file.setWritable(false, false);
            restricted &= file.setReadable(true, true) & file.setWritable(true, true);
            if (directory) restricted &= file.setExecutable(true, true);
            if (!restricted) throw new java.io.IOException("无法将 SSH 私钥权限限制为当前用户。");
        }
    }

    private void loginWithSsh() {
        String platform = String.valueOf(sshPlatform.getSelectedItem());
        String username = sshUser.getText().trim();
        String keyPath = sshKey.getText().trim();
        String passphrase = new String(sshPass.getPassword());
        if (username.isEmpty()) {
            showError("请输入平台用户名。");
            sshUser.requestFocusInWindow();
            return;
        }
        if (keyPath.isEmpty()) {
            showError("请选择 SSH 私钥文件。");
            return;
        }
        File key = new File(keyPath);
        if (!key.isFile()) {
            showError("私钥文件不存在：" + keyPath);
            return;
        }
        Account existing = AccountStore.findBy(platform, username);
        if (existing != null) {
            existing.setAuthType(Account.AUTH_SSH);
            existing.setSshKeyPath(keyPath);
            existing.setPassphrase(passphrase);
            existing.setPlainSecret(null);
            if (passphrase.isEmpty()) {
                existing.setSecretEnc(null);
                existing.setSecretHash(null);
            } else {
                existing.setSecretEnc(CryptoUtil.encrypt(passphrase));
                existing.setSecretHash(CryptoUtil.hashSecret(passphrase));
            }
            if (existing.getId() > 0) {
                AccountStore.update(existing);
            }
            enterApp(existing);
            return;
        }
        Account account = new Account();
        account.setPlatform(platform);
        account.setUsername(username);
        account.setAuthType(Account.AUTH_SSH);
        account.setSshKeyPath(keyPath);
        account.setPassphrase(passphrase);
        if (!passphrase.isEmpty()) {
            account.setSecretEnc(CryptoUtil.encrypt(passphrase));
            account.setSecretHash(CryptoUtil.hashSecret(passphrase));
        }
        AccountStore.insert(account);
        enterApp(account);
    }

    private void loginAsGuest() {
        Account guest = new Account();
        guest.setPlatform("本地");
        guest.setUsername("guest");
        guest.setAuthType(Account.AUTH_GUEST);
        enterApp(guest);
    }

    private void enterApp(Account account) {
        AppContext.setAccount(account);
        AccountStore.touchLogin(account);
        com.gitui.data.SessionStore.save(account);
        MainFrame frame = new MainFrame();
        frame.setVisible(true);
        dispose();
        if (account.isGuest()) {
            AppContext.toastInfo("已进入本地访客模式，打开或初始化仓库即可开始");
        } else {
            AppContext.toast("欢迎回来，" + account.getUsername(), true);
        }
    }

    private void showError(String message) {
        errorLabel.setText("<html><div style='width:316px'>" + Ui.escape(message) + "</div></html>");
    }

    private void prefillLastAccount() {
        try {
            List<Account> accounts = AccountStore.listAll();
            for (Account account : accounts) {
                if (account.isGuest()) {
                    continue;
                }
                prefillLabel.setText("上次登录：" + account.getUsername() + " · " + account.getPlatform());
                prefillLabel.setVisible(true);
                if (Account.AUTH_SSH.equals(account.getAuthType())) {
                    segmented.select(1);
                    switchMode(1);
                    sshPlatform.setSelectedItem(account.getPlatform());
                    sshUser.setText(account.getUsername());
                    if (account.getSshKeyPath() != null) {
                        sshKey.setText(account.getSshKeyPath());
                    }
                } else {
                    segmented.select(0);
                    switchMode(0);
                    tokenPlatform.setSelectedItem(account.getPlatform());
                    tokenUser.setText(account.getUsername());
                }
                break;
            }
        } catch (Exception ignored) {
        }
    }

    private void installDrag(Component component, MouseAdapter handler) {
        component.addMouseListener(handler);
        component.addMouseMotionListener(handler);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (child instanceof AbstractButton) {
                    continue;
                }
                installDrag(child, handler);
            }
        }
    }

    private final class DragHandler extends MouseAdapter {
        private Point pressScreen;
        private Point pressLocation;

        @Override
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e)) {
                return;
            }
            pressScreen = e.getLocationOnScreen();
            pressLocation = getLocation();
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (pressScreen == null) {
                return;
            }
            Point now = e.getLocationOnScreen();
            setLocation(pressLocation.x + now.x - pressScreen.x,
                    pressLocation.y + now.y - pressScreen.y);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            pressScreen = null;
        }
    }

    /**
     * 三段式选择器。
     */
    private static final class SegmentedControl extends JPanel {
        private final JToggleButton[] segments;
        private IntConsumer onChange;

        SegmentedControl(String[] labels) {
            setOpaque(false);
            setLayout(new GridLayout(1, labels.length, 4, 0));
            setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            segments = new JToggleButton[labels.length];
            ButtonGroup group = new ButtonGroup();
            for (int i = 0; i < labels.length; i++) {
                SegmentButton button = new SegmentButton(labels[i]);
                final int index = i;
                button.addActionListener(e -> fire(index));
                group.add(button);
                add(button);
                segments[i] = button;
            }
            segments[0].setSelected(true);
        }

        void setOnChange(IntConsumer listener) {
            this.onChange = listener;
        }

        void select(int index) {
            if (index >= 0 && index < segments.length) {
                segments[index].setSelected(true);
                fire(index);
            }
        }

        private void fire(int index) {
            if (onChange != null) {
                onChange.accept(index);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(new Color(255, 255, 255, 26));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class SegmentButton extends JToggleButton {
        SegmentButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Theme.font(12));
            setForeground(Theme.SUBTEXT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (isSelected()) {
                g2.setColor(new Color(Theme.ACCENT.getRed(), Theme.ACCENT.getGreen(),
                        Theme.ACCENT.getBlue(), 56));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 9, 9);
                g2.setColor(new Color(Theme.ACCENT.getRed(), Theme.ACCENT.getGreen(),
                        Theme.ACCENT.getBlue(), 130));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 9, 9);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillRoundRect(0, 0, w - 1, h - 1, 9, 9);
            }
            g2.dispose();
            setForeground(isSelected() ? Theme.TEXT : Theme.SUBTEXT);
            setFont(isSelected() ? Theme.bold(12) : Theme.font(12));
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Ui.setupLookAndFeel();
            new LoginFrame().setVisible(true);
        });
    }
}
