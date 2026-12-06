package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.OperationLogger;
import com.gitui.data.Account;
import com.gitui.data.Db;
import com.gitui.ui.components.Avatar;
import com.gitui.ui.components.Badge;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.IconBadge;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 设置：强调色切换、账号信息、本地数据路径与关于信息。
 */
public class SettingsPanel extends JPanel implements ScreenPanel {

    private final List<ThemeOption> themeOptions = new ArrayList<>();
    private final JLabel themeHint = Ui.muted("");
    private final JLabel fontValue = Ui.label("100%", 12, Font.BOLD, Theme.ACCENT);

    public SettingsPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("设置", 22));
        texts.add(Box.createVerticalStrut(4));
        texts.add(Ui.sub("个性化外观、账号安全与本地数据管理"));
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton reset = new PillButton("恢复默认外观", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        reset.addActionListener(e -> { applyTheme(0); applyFontScale(100); });
        actions.add(reset);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridLayout(2, 2, 14, 14));
        body.setOpaque(false);
        body.add(buildAppearanceCard());
        body.add(buildAccountCard());
        body.add(buildDataCard());
        body.add(buildAboutCard());
        return body;
    }

    private JPanel buildAppearanceCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 14));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("外观主题", "选择界面配色与文字大小，即时应用到整个应用"), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JPanel options = new JPanel(new GridLayout(1, 3, 10, 0));
        options.setOpaque(false);
        String[] names = {"若叶青", "炫酷黑", "冷静白"};
        String[] descriptions = {"青绿 · 淡黄", "深色 · 荧青", "浅色 · 静谧"};
        Color[] swatches = {new Color(0x79, 0xC7, 0xA0), new Color(0x67, 0xE0, 0xBE),
                new Color(0x76, 0xA9, 0x88)};
        for (int i = 0; i < names.length; i++) {
            ThemeOption option = new ThemeOption(i, names[i], descriptions[i], swatches[i]);
            themeOptions.add(option);
            options.add(option);
        }
        body.add(options);
        body.add(Box.createVerticalStrut(16));

        JPanel fontHeader = new JPanel(new BorderLayout(8, 0));
        fontHeader.setOpaque(false);
        fontHeader.add(Ui.label("界面字体大小", 12, Font.BOLD, Theme.SUBTEXT), BorderLayout.WEST);
        fontHeader.add(fontValue, BorderLayout.EAST);
        body.add(fontHeader);
        JSlider slider = new JSlider(85, 130, Math.round(Theme.fontScale * 100));
        slider.setOpaque(false);
        slider.setMajorTickSpacing(15);
        slider.setMinorTickSpacing(5);
        slider.setPaintTicks(true);
        slider.setFocusable(false);
        slider.setToolTipText("调整全局界面字号：85% 至 130%");
        slider.addChangeListener(e -> {
            int value = slider.getValue();
            fontValue.setText(value + "%");
            if (!slider.getValueIsAdjusting()) applyFontScale(value);
        });
        body.add(slider);
        JPanel scaleLabels = new JPanel(new BorderLayout());
        scaleLabels.setOpaque(false);
        scaleLabels.add(Ui.muted("紧凑"), BorderLayout.WEST);
        scaleLabels.add(Ui.muted("舒适"), BorderLayout.CENTER);
        scaleLabels.add(Ui.muted("大字"), BorderLayout.EAST);
        body.add(scaleLabels);
        card.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(themeHint, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        refreshThemeState();
        return card;
    }

    private JPanel buildAccountCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("账号与安全", "凭据使用 AES/GCM 加密，仅保存在本机"), BorderLayout.NORTH);

        Account account = AppContext.account();
        String username = account == null ? "未登录" : account.getUsername();
        String platform = account == null ? "—" : account.getPlatform();
        String auth = account == null ? "—" : account.isSsh() ? "SSH 私钥认证"
                : account.isGuest() ? "访客模式" : "访问令牌认证";

        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.X_AXIS));
        identity.setAlignmentX(Component.LEFT_ALIGNMENT);
        Avatar avatar = new Avatar(46);
        avatar.setName(username);
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel name = Ui.title(username, 15);
        JLabel meta = Ui.sub(platform + " · " + auth);
        names.add(name);
        names.add(Box.createVerticalStrut(4));
        names.add(meta);
        identity.add(avatar);
        identity.add(Box.createHorizontalStrut(12));
        identity.add(names);
        identity.add(Box.createHorizontalGlue());

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(identity);
        center.add(Box.createVerticalStrut(12));
        JLabel tip = Ui.muted(account != null && account.isGuest()
                ? "访客模式不会保存任何凭据，也无法执行远程推送。"
                : "账号凭据保存于本地 H2 数据库，可随时清除。");
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(tip);
        center.add(Box.createVerticalStrut(14));
        center.add(infoRow("认证方式", auth));
        center.add(Box.createVerticalStrut(8));
        center.add(infoRow("凭据状态", account == null || account.isGuest() ? "未保存" : "AES-256-GCM 已加密"));
        center.add(Box.createVerticalStrut(8));
        center.add(infoRow("最近登录", account == null || account.getLastLoginAt() == null
                ? "—" : Ui.formatDate(account.getLastLoginAt(), "yyyy-MM-dd HH:mm")));
        center.add(Box.createVerticalGlue());
        card.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.X_AXIS));
        PillButton credentials = new PillButton("设置推送凭据", VectorIcons.Kind.KEY,
                PillButton.Style.SOFT);
        credentials.addActionListener(e -> CredentialDialog.show(this, () -> {
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.refreshRepoChrome();
            }
        }));
        PillButton logout = new PillButton("退出登录", VectorIcons.Kind.LOGOUT, PillButton.Style.DANGER);
        logout.addActionListener(e -> logout());
        footer.add(credentials);
        footer.add(Box.createHorizontalStrut(8));
        footer.add(logout);
        footer.add(Box.createHorizontalGlue());
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildDataCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("本地数据", "数据库、日志与当前仓库位置"), BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        File dataDir = new File("data").getAbsoluteFile();
        File logFile = OperationLogger.logFile().getAbsoluteFile();
        File repoDir = AppContext.repoDir();
        list.add(dataRow(VectorIcons.Kind.FOLDER, "H2 数据库", dataDir.getPath(), dataDir));
        list.add(Box.createVerticalStrut(8));
        list.add(dataRow(VectorIcons.Kind.LOG, "操作日志", logFile.getPath(), logFile.getParentFile()));
        list.add(Box.createVerticalStrut(8));
        list.add(dataRow(VectorIcons.Kind.REPO, "当前仓库", repoDir == null ? "未打开仓库" : repoDir.getAbsolutePath(), repoDir));
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel infoRow(String name, String value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JLabel key = Ui.muted(name);
        JLabel val = Ui.label(value, 12, Font.PLAIN, Theme.TEXT);
        row.add(key, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private JPanel dataRow(VectorIcons.Kind kind, String name, String path, File target) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        IconBadge badge = new IconBadge(kind, 30);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.strong(name));
        texts.add(Box.createVerticalStrut(3));
        JLabel pathLabel = Ui.muted(Ui.truncate(path, 44));
        pathLabel.setToolTipText(path);
        texts.add(pathLabel);
        PillButton open = new PillButton("打开", VectorIcons.Kind.FOLDER, PillButton.Style.GHOST);
        open.setEnabled(target != null);
        open.addActionListener(e -> openPath(target));
        row.add(badge, BorderLayout.WEST);
        row.add(texts, BorderLayout.CENTER);
        row.add(open, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return row;
    }

    private JPanel buildAboutCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("关于 GitUI", "Git 可视化桌面客户端"), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel version = Ui.strong("GitUI v1.0.0");
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel desc = Ui.label("<html><div style='width:400px'>基于 Swing 的 Git 可视化桌面客户端，"
                + "覆盖仓库管理、暂存提交、分支合并、远程推送、版本回退与操作审计，"
                + "并内置可选的大模型提交助手。</div></html>", 11, Font.PLAIN, Theme.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(version);
        body.add(Box.createVerticalStrut(6));
        body.add(desc);
        body.add(Box.createVerticalStrut(12));

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(new Badge("Java Swing", Theme.INFO));
        chips.add(new Badge("JGit", Theme.ACCENT));
        chips.add(new Badge("H2 Database", Theme.SUCCESS));
        chips.add(new Badge("FlatLaf", Theme.WARNING));
        chips.add(new Badge("JSch", Theme.DANGER));
        body.add(chips);
        body.add(Box.createVerticalStrut(12));
        JLabel modules = Ui.muted("8 个功能模块 · JDBC + 多线程 + Stream + 网络编程");
        modules.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(modules);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        refreshThemeState();
    }

    private void applyTheme(int index) {
        if (Theme.themeIndex == index) {
            refreshThemeState();
            return;
        }
        Color oldText = Theme.TEXT;
        Color oldSubtext = Theme.SUBTEXT;
        Color oldMuted = Theme.MUTED;
        Theme.setTheme(index);
        Ui.applyAccent();
        Db.putSetting("theme", String.valueOf(index));
        refreshThemeState();
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.reloadScreens();
            frame.refreshTheme(oldText, oldSubtext, oldMuted);
        }
        AppContext.toast("已切换主题：" + new String[]{"若叶青", "炫酷黑", "冷静白"}[index], true);
    }

    private void applyFontScale(int percent) {
        float oldScale = Theme.fontScale;
        Theme.setFontScale(percent / 100f);
        Db.putSetting("font.scale", String.valueOf(percent));
        fontValue.setText(percent + "%");
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.applyFontScale(oldScale, Theme.fontScale);
            frame.revalidate();
            frame.repaint();
        }
    }

    private void refreshThemeState() {
        String[] names = {"若叶青", "炫酷黑", "冷静白"};
        themeHint.setText("当前主题：" + names[Theme.themeIndex]);
        for (ThemeOption option : themeOptions) {
            option.repaint();
        }
    }

    private void logout() {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.logout();
            return;
        }
        AppContext.logout();
        new LoginFrame().setVisible(true);
    }

    private void openPath(File target) {
        if (target == null) {
            return;
        }
        if (!target.exists()) {
            AppContext.toast("路径不存在：" + target.getAbsolutePath(), false);
            return;
        }
        if (!Desktop.isDesktopSupported()) {
            AppContext.toast("当前系统不支持打开文件", false);
            return;
        }
        try {
            Desktop.getDesktop().open(target);
        } catch (Exception e) {
            AppContext.toast("无法打开：" + e.getMessage(), false);
        }
    }

    private static final class ThemeOption extends JComponent {
        private final int index;
        private final String name;
        private final String description;
        private final Color color;

        ThemeOption(int index, String name, String description, Color color) {
            this.index = index;
            this.name = name;
            this.description = description;
            this.color = color;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("切换到" + name + "主题");
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    SettingsPanel panel = (SettingsPanel) javax.swing.SwingUtilities
                            .getAncestorOfClass(SettingsPanel.class, ThemeOption.this);
                    if (panel != null) {
                        panel.applyTheme(ThemeOption.this.index);
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(120, 112);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean selected = Theme.themeIndex == index;
            int w = getWidth();
            int h = getHeight();
            g2.setColor(selected ? Theme.alpha(color, 26) : new Color(255, 255, 255, 8));
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(selected ? Theme.alpha(color, 170) : new Color(255, 255, 255, 30));
            g2.setStroke(new BasicStroke(selected ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            int cx = w / 2;
            int cy = 34;
            Color sampleBg = index == 0 ? new Color(0xD1, 0xE9, 0xDE)
                    : index == 1 ? new Color(0x0A, 0x10, 0x18) : new Color(0xF4, 0xF7, 0xF4);
            Color samplePanel = index == 0 ? new Color(0xF4, 0xF8, 0xF2)
                    : index == 1 ? new Color(0x1A, 0x25, 0x33) : Color.WHITE;
            g2.setColor(Theme.alpha(color, selected ? 55 : 32));
            g2.fillRoundRect(cx - 28, cy - 21, 56, 42, 9, 9);
            g2.setColor(sampleBg);
            g2.fillRoundRect(cx - 25, cy - 18, 50, 36, 7, 7);
            g2.setColor(samplePanel);
            g2.fillRoundRect(cx - 20, cy - 11, 39, 22, 5, 5);
            g2.setColor(color);
            g2.fillRoundRect(cx - 16, cy - 7, 11, 3, 2, 2);
            g2.setColor(index == 1 ? new Color(0x91, 0xA5, 0xA2) : new Color(0x8B, 0x9B, 0x91));
            g2.fillRoundRect(cx - 16, cy, 26, 2, 2, 2);
            g2.fillRoundRect(cx - 16, cy + 5, 20, 2, 2, 2);
            if (selected) {
                g2.setColor(index == 1 ? Color.WHITE : Theme.TEXT);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(w - 18, 10, w - 14, 14);
                g2.drawLine(w - 14, 14, w - 8, 7);
            }

            g2.setFont(Theme.font(12).deriveFont(Font.BOLD));
            g2.setColor(selected ? Theme.TEXT : Theme.SUBTEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(name, (w - fm.stringWidth(name)) / 2, h - 30);
            g2.setFont(Theme.font(10));
            FontMetrics dfm = g2.getFontMetrics();
            g2.setColor(Theme.MUTED);
            g2.drawString(description, (w - dfm.stringWidth(description)) / 2, h - 12);
            g2.dispose();
        }
    }
}
