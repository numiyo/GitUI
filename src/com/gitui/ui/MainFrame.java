package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.data.Account;
import com.gitui.ui.components.Avatar;
import com.gitui.ui.components.BackgroundPanel;
import com.gitui.ui.components.FrameOverlay;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.LogoMark;
import com.gitui.ui.components.NavButton;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.TaskSpinner;
import com.gitui.ui.components.VectorIcons;
import com.gitui.ui.components.WindowButton;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.EnumMap;
import java.util.Map;

/**
 * 主窗口：无边框毛玻璃工作台，左侧导航 + 八个功能模块 + 底部状态栏。
 */
public class MainFrame extends JFrame {

    public enum Screen {
        DASHBOARD("仪表盘", VectorIcons.Kind.DASHBOARD, false),
        QUICK("快速上传", VectorIcons.Kind.UPLOAD, false),
        REPOS("仓库管理", VectorIcons.Kind.REPO, false),
        HISTORY("提交历史", VectorIcons.Kind.HISTORY, true),
        WORKTREE("工作区", VectorIcons.Kind.WORKTREE, true),
        BRANCHES("分支管理", VectorIcons.Kind.BRANCH, true),
        REMOTE("远程同步", VectorIcons.Kind.SYNC, true),
        README("README 编辑器", VectorIcons.Kind.SPARK, false),
        LOGS("操作日志", VectorIcons.Kind.LOG, false),
        SETTINGS("设置", VectorIcons.Kind.SETTINGS, false);

        private final String label;
        private final VectorIcons.Kind icon;
        private final boolean requiresRepo;

        Screen(String label, VectorIcons.Kind icon, boolean requiresRepo) {
            this.label = label;
            this.icon = icon;
            this.requiresRepo = requiresRepo;
        }

        public String label() {
            return label;
        }

        public boolean requiresRepo() {
            return requiresRepo;
        }
    }

    private final FrameOverlay overlay;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);
    private final Map<Screen, JComponent> screens = new EnumMap<>(Screen.class);
    private final Map<Screen, NavButton> navButtons = new EnumMap<>(Screen.class);
    private final javax.swing.JLabel platformWarn = new javax.swing.JLabel();
    private String mismatchPromptedFor;
    private final RepoChip repoChip = new RepoChip();
    private final JLabel statusBranch = Ui.label("未打开仓库", 12, Font.PLAIN, Theme.SUBTEXT);
    private final JLabel statusPath = Ui.muted("");
    private final JLabel taskLabel = Ui.label("", 11, Font.BOLD, Theme.ACCENT);
    private final TaskSpinner taskSpinner = new TaskSpinner();
    private final PillButton cancelTaskButton = new PillButton("取消任务", VectorIcons.Kind.CLOSE,
            PillButton.Style.GHOST);
    private final JLabel aiLabel = Ui.label("", 11, Font.PLAIN, Theme.MUTED);
    private final JLabel clockLabel = Ui.muted("");
    private final WindowButton maxButton = new WindowButton(VectorIcons.Kind.MAXIMIZE, false);

    private Screen current = Screen.DASHBOARD;
    private Rectangle normalBounds;
    private int taskCount;

    public MainFrame() {
        super("GitUI · Git 可视化工作台");
        setUndecorated(true);
        setResizable(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1400, Math.max(1120, screen.width - 80)),
                Math.min(880, Math.max(700, screen.height - 90)));
        setLocationRelativeTo(null);
        setIconImage(buildAppIcon());

        overlay = new FrameOverlay(this);
        setGlassPane(overlay);
        overlay.setVisible(true);

        buildUi();
        AppContext.setMainFrame(this);
        AppContext.addRepoListener(() -> SwingUtilities.invokeLater(this::onRepoChanged));

        addWindowStateListener(e -> refreshMaxButton());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                AppContext.closeForExit();
                dispose();
                System.exit(0);
            }
        });

        Timer clock = new Timer(20000, e -> updateClock());
        clock.start();
        updateClock();
        refreshRepoChrome();
        refreshAiChrome();
        navigate(Screen.DASHBOARD);
        SwingUtilities.invokeLater(() -> {
            if (!"true".equals(com.gitui.data.Db.getSetting("guide.done", "false"))) {
                showGuide();
            }
        });
    }

    private void buildUi() {
        BackgroundPanel root = new BackgroundPanel(new BorderLayout());
        setContentPane(root);

        root.add(buildTitleBar(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildTitleBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(9, 16, 5, 8));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS));
        LogoMark logo = new LogoMark(28);
        brand.add(logo);
        brand.add(Box.createHorizontalStrut(10));
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel name = Ui.title("GitUI", 14);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tagline = Ui.muted("Git 可视化工作台");
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        names.add(name);
        names.add(Box.createVerticalStrut(1));
        names.add(tagline);
        brand.add(names);
        bar.add(brand, BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        JPanel chipWrap = new JPanel();
        chipWrap.setOpaque(false);
        chipWrap.setLayout(new BoxLayout(chipWrap, BoxLayout.X_AXIS));
        chipWrap.add(Box.createHorizontalGlue());
        PillButton credentialButton = new PillButton("凭据", VectorIcons.Kind.KEY,
                PillButton.Style.GHOST);
        credentialButton.setToolTipText("填写访问令牌或 SSH 私钥，保存后立即用于推送");
        credentialButton.addActionListener(e -> CredentialDialog.show(this, this::refreshRepoChrome));
        platformWarn.setFont(Theme.font(11));
        platformWarn.setForeground(Theme.WARNING);
        platformWarn.setVisible(false);
        platformWarn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        platformWarn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (platformWarn.isVisible()) {
                    PlatformFixDialog.show(MainFrame.this, platformWarn.getText());
                }
            }
        });
        chipWrap.add(platformWarn);
        chipWrap.add(Box.createHorizontalStrut(10));
        chipWrap.add(credentialButton);
        chipWrap.add(Box.createHorizontalStrut(10));
        chipWrap.add(repoChip);
        chipWrap.add(Box.createHorizontalStrut(12));
        center.add(chipWrap, BorderLayout.CENTER);
        bar.add(center, BorderLayout.CENTER);

        JPanel windows = new JPanel();
        windows.setOpaque(false);
        windows.setLayout(new BoxLayout(windows, BoxLayout.X_AXIS));
        WindowButton minButton = new WindowButton(VectorIcons.Kind.MINIMIZE, false);
        WindowButton closeButton = new WindowButton(VectorIcons.Kind.CLOSE, true);
        minButton.setToolTipText("最小化");
        minButton.addActionListener(e -> setState(JFrame.ICONIFIED));
        maxButton.addActionListener(e -> toggleMaximize());
        closeButton.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        windows.add(minButton);
        windows.add(Box.createHorizontalStrut(2));
        windows.add(maxButton);
        windows.add(Box.createHorizontalStrut(2));
        windows.add(closeButton);
        bar.add(windows, BorderLayout.EAST);

        TitleDragHandler drag = new TitleDragHandler();
        installDrag(bar, drag);
        return bar;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(buildSidebar(), BorderLayout.WEST);

        cardHost.setOpaque(false);
        cardHost.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 18));
        body.add(cardHost, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildSidebar() {
        SidebarPanel sidebar = new SidebarPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(216, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 16, 14, 16));

        sidebar.add(buildUserCard(), BorderLayout.NORTH);
        sidebar.add(buildNav(), BorderLayout.CENTER);
        sidebar.add(buildSidebarFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildUserCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(10, 0));
        card.radius(14).tint(22);
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        Account account = AppContext.account();
        String name = account == null ? "本地访客" : account.isGuest() ? "本地访客" : account.getUsername();
        Avatar avatar = new Avatar(38);
        avatar.setName(name);
        card.add(avatar, BorderLayout.WEST);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel title = Ui.strong(Ui.truncate(name, 14));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = Ui.muted(account == null ? "本地模式"
                : account.isGuest() ? "本地模式 · 无需联网"
                : account.getPlatform() + " · " + (account.isSsh() ? "SSH 私钥" : "令牌登录"));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(Box.createVerticalGlue());
        texts.add(title);
        texts.add(Box.createVerticalStrut(3));
        texts.add(sub);
        texts.add(Box.createVerticalGlue());
        card.add(texts, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildNav() {
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));

        ButtonGroup group = new ButtonGroup();
        addSection(nav, "工作台");
        addNav(nav, group, Screen.DASHBOARD);
        addNav(nav, group, Screen.QUICK);
        addNav(nav, group, Screen.REPOS);
        addSection(nav, "仓库");
        addNav(nav, group, Screen.HISTORY);
        addNav(nav, group, Screen.WORKTREE);
        addNav(nav, group, Screen.BRANCHES);
        addNav(nav, group, Screen.REMOTE);
        addSection(nav, "创作");
        addNav(nav, group, Screen.README);
        addSection(nav, "系统");
        addNav(nav, group, Screen.LOGS);
        addNav(nav, group, Screen.SETTINGS);
        return nav;
    }

    private void addSection(JPanel nav, String text) {
        JLabel label = Ui.muted(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 0));
        nav.add(label);
    }

    private void addNav(JPanel nav, ButtonGroup group, Screen screen) {
        NavButton button = new NavButton(screen.label(), screen.icon);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setToolTipText(screen.label() + (screen.requiresRepo() ? "（需要打开仓库）" : ""));
        button.addActionListener(e -> navigate(screen));
        group.add(button);
        nav.add(button);
        nav.add(Box.createVerticalStrut(3));
        navButtons.put(screen, button);
    }

    private JPanel buildSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));

        PillButton logout = new PillButton("退出登录", VectorIcons.Kind.LOGOUT, PillButton.Style.GHOST);
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logout.addActionListener(e -> logout());

        JLabel version = Ui.muted("GitUI v1.0 · 本地 Git 工作台");
        version.setFont(Theme.font(10));
        version.setAlignmentX(Component.CENTER_ALIGNMENT);
        version.setHorizontalAlignment(SwingConstants.CENTER);

        PillButton guide = new PillButton("使用指南", VectorIcons.Kind.STAR, PillButton.Style.GHOST);
        guide.setAlignmentX(Component.CENTER_ALIGNMENT);
        guide.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        guide.addActionListener(e -> showGuide());
        footer.add(guide);
        footer.add(Box.createVerticalStrut(6));
        footer.add(logout);
        footer.add(Box.createVerticalStrut(8));
        footer.add(version);
        return footer;
    }

    private JPanel buildStatusBar() {
        StatusBar bar = new StatusBar(new BorderLayout(10, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 16));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        JLabel branchIcon = new JLabel(VectorIcons.icon(VectorIcons.Kind.BRANCH, 13, Theme.ACCENT));
        left.add(branchIcon);
        left.add(Box.createHorizontalStrut(6));
        left.add(statusBranch);
        left.add(Box.createHorizontalStrut(12));
        left.add(statusPath);
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.add(aiLabel);
        right.add(Box.createHorizontalStrut(14));
        right.add(taskSpinner);
        right.add(Box.createHorizontalStrut(5));
        right.add(taskLabel);
        cancelTaskButton.setVisible(false);
        cancelTaskButton.setToolTipText("请求中断后台任务；当前 Git 网络步骤可能需要结束后才停止");
        cancelTaskButton.addActionListener(e -> {
            TaskRunner.cancelAll();
            toast("已请求取消后台任务", FrameOverlay.ToastType.INFO);
        });
        right.add(Box.createHorizontalStrut(6));
        right.add(cancelTaskButton);
        right.add(Box.createHorizontalStrut(16));
        JLabel clockIcon = new JLabel(VectorIcons.icon(VectorIcons.Kind.CLOCK, 12, Theme.MUTED));
        right.add(clockIcon);
        right.add(Box.createHorizontalStrut(5));
        right.add(clockLabel);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private static final class StatusBar extends JPanel {
        StatusBar(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(3, 6, 13, 120));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 16));
            g2.drawLine(0, 0, getWidth(), 0);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class SidebarPanel extends JPanel {
        SidebarPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Color top = Theme.themeIndex == 1 ? new Color(0x08, 0x0C, 0x13, 232)
                    : Theme.mix(Theme.PANEL_DARK, Theme.ACCENT, 0.22f);
            Color bottom = Theme.themeIndex == 1 ? new Color(0x10, 0x18, 0x24, 238)
                    : Theme.mix(Theme.PANEL_DARK_2, Theme.ACCENT, 0.12f);
            g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bottom));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Theme.alpha(Theme.ACCENT, 48));
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class RepoChip extends JPanel {
        private final JLabel nameLabel = Ui.strong("未打开仓库");
        private final JLabel branchLabel = Ui.label("", 11, Font.BOLD, Theme.ACCENT);
        private final JLabel branchIcon = new JLabel(VectorIcons.icon(VectorIcons.Kind.BRANCH, 12, Theme.ACCENT));

        RepoChip() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
            setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            nameLabel.setFont(Theme.font(12));
            JLabel repoIcon = new JLabel(VectorIcons.icon(VectorIcons.Kind.REPO, 14, Theme.SUBTEXT));
            add(repoIcon);
            add(Box.createHorizontalStrut(7));
            add(nameLabel);
            add(Box.createHorizontalStrut(9));
            add(branchIcon);
            add(Box.createHorizontalStrut(5));
            add(branchLabel);
            branchIcon.setVisible(false);
        }

        void setRepo(String name, String branch) {
            nameLabel.setText(Ui.truncate(name, 26));
            boolean hasBranch = branch != null && !branch.isEmpty();
            branchLabel.setText(hasBranch ? branch : "");
            branchLabel.setForeground(Theme.ACCENT);
            branchIcon.setIcon(VectorIcons.icon(VectorIcons.Kind.BRANCH, 12, Theme.ACCENT));
            branchLabel.setVisible(hasBranch);
            branchIcon.setVisible(hasBranch);
            setToolTipText(name);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fillRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
            g2.setColor(new Color(255, 255, 255, 34));
            g2.drawRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class TitleDragHandler extends MouseAdapter {
        private Point pressScreen;
        private Point pressLocation;
        private boolean dragging;

        @Override
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e)) {
                return;
            }
            MainFrame frame = (MainFrame) SwingUtilities.getWindowAncestor((Component) e.getSource());
            if (frame == null) {
                return;
            }
            if (e.getClickCount() == 2) {
                frame.toggleMaximize();
                return;
            }
            pressScreen = e.getLocationOnScreen();
            pressLocation = frame.getLocation();
            dragging = false;
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (pressScreen == null) {
                return;
            }
            MainFrame frame = (MainFrame) SwingUtilities.getWindowAncestor((Component) e.getSource());
            if (frame == null || frame.isMaximizedState()) {
                return;
            }
            Point now = e.getLocationOnScreen();
            int dx = now.x - pressScreen.x;
            int dy = now.y - pressScreen.y;
            if (!dragging && Math.abs(dx) + Math.abs(dy) < 4) {
                return;
            }
            dragging = true;
            frame.setLocation(pressLocation.x + dx, pressLocation.y + dy);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            pressScreen = null;
            dragging = false;
        }
    }

    private void installDrag(Component component, TitleDragHandler handler) {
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

    public boolean isMaximizedState() {
        return (getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
    }

    public void toggleMaximize() {
        if (isMaximizedState()) {
            setExtendedState(JFrame.NORMAL);
            if (normalBounds != null) {
                setBounds(normalBounds);
            }
        } else {
            normalBounds = getBounds();
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        refreshMaxButton();
    }

    private void refreshMaxButton() {
        maxButton.setKind(isMaximizedState() ? VectorIcons.Kind.RESTORE : VectorIcons.Kind.MAXIMIZE);
    }

    private void navigateTo(Screen screen) {
        JComponent panel = screens.get(screen);
        if (panel == null) {
            panel = createScreen(screen);
            screens.put(screen, panel);
            cardHost.add(panel, screen.name());
        }
        cards.show(cardHost, screen.name());
    }

    public void navigate(Screen target) {
        if (target.requiresRepo() && !AppContext.hasRepo()) {
            toast("请先在「仓库管理」中打开、初始化或克隆一个仓库", FrameOverlay.ToastType.ERROR);
            NavButton currentButton = navButtons.get(current);
            if (currentButton != null) {
                currentButton.setSelected(true);
            }
            return;
        }
        current = target;
        navigateTo(target);
        NavButton button = navButtons.get(target);
        if (button != null) {
            button.setSelected(true);
        }
        JComponent panel = screens.get(target);
        if (panel instanceof ScreenPanel) {
            try {
                ((ScreenPanel) panel).onShow();
            } catch (Exception ignored) {
            }
        }
        refreshStatus();
        cardHost.revalidate();
        cardHost.repaint();
    }

    public Screen currentScreen() {
        return current;
    }

    /**
     * 主题切换后重建界面：丢弃已缓存的页面，重新构建当前页并刷新全部装饰。
     */
    public void reloadScreens() {
        screens.clear();
        cardHost.removeAll();
        navigateTo(current);
        NavButton button = navButtons.get(current);
        if (button != null) {
            button.setSelected(true);
        }
        JComponent panel = screens.get(current);
        if (panel instanceof ScreenPanel) {
            try {
                ((ScreenPanel) panel).onShow();
            } catch (Exception ignored) {
            }
        }
        refreshRepoChrome();
        repaint();
    }

    public void refreshTheme(Color oldText, Color oldSubtext, Color oldMuted) {
        refreshThemeColors(this, oldText, oldSubtext, oldMuted);
        SwingUtilities.updateComponentTreeUI(this);
        repaint();
    }

    private static void refreshThemeColors(Component component, Color oldText, Color oldSubtext, Color oldMuted) {
        Color foreground = component.getForeground();
        if (oldText.equals(foreground)) component.setForeground(Theme.TEXT);
        else if (oldSubtext.equals(foreground)) component.setForeground(Theme.SUBTEXT);
        else if (oldMuted.equals(foreground)) component.setForeground(Theme.MUTED);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                refreshThemeColors(child, oldText, oldSubtext, oldMuted);
            }
        }
    }

    public void applyFontScale(float oldScale, float newScale) {
        float ratio = newScale / Math.max(0.01f, oldScale);
        scaleFonts(this, ratio);
    }

    private static void scaleFonts(Component component, float ratio) {
        if (component.getFont() != null) {
            java.awt.Font font = component.getFont();
            component.setFont(font.deriveFont(Math.max(9f, Math.min(30f, font.getSize2D() * ratio))));
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) scaleFonts(child, ratio);
        }
    }

    private JComponent createScreen(Screen screen) {
        switch (screen) {
            case QUICK:
                return new QuickUploadPanel();
            case REPOS:
                return new RepoPanel();
            case HISTORY:
                return new HistoryPanel();
            case WORKTREE:
                return new WorkingTreePanel();
            case BRANCHES:
                return new BranchPanel();
            case REMOTE:
                return new RemotePanel();
            case README:
                return new MarkdownPanel();
            case LOGS:
                return new LogsPanel();
            case SETTINGS:
                return new SettingsPanel();
            case DASHBOARD:
            default:
                return new DashboardPanel();
        }
    }

    private void onRepoChanged() {
        refreshRepoChrome();
        if (!AppContext.hasRepo() && current.requiresRepo()) {
            navigate(Screen.DASHBOARD);
            return;
        }
        JComponent panel = screens.get(current);
        if (panel instanceof ScreenPanel) {
            try {
                ((ScreenPanel) panel).onShow();
            } catch (Exception ignored) {
            }
        }
    }

    public void refreshRepoChrome() {
        if (AppContext.hasRepo()) {
            String branch = "";
            try {
                branch = AppContext.git().currentBranchDisplay();
            } catch (Exception ignored) {
            }
            repoChip.setRepo(AppContext.repoName(), branch);
            refreshPlatformWarning();
            statusBranch.setText(String.valueOf(branch));
            statusPath.setText(AppContext.repoPath());
            statusPath.setToolTipText(AppContext.repoPath());
        } else {
            repoChip.setRepo("未打开仓库", "");
            platformWarn.setVisible(false);
            statusBranch.setText("未打开仓库");
            statusPath.setText("");
        }
        refreshStatus();
    }

    /** 打开仓库后立刻检查远程地址与登录平台是否匹配，顶栏给出可点击提醒。 */
    private void refreshPlatformWarning() {
        String hint = null;
        try {
            if (AppContext.hasRepo() && AppContext.git() != null) {
                hint = com.gitui.core.RemoteGuard.mismatch(AppContext.git().remoteUrl(),
                        AppContext.account());
            }
        } catch (Exception ignored) {
        }
        if (hint == null) {
            platformWarn.setVisible(false);
            return;
        }
        String target = com.gitui.core.RemoteGuard.hostPlatform(
                AppContext.git() == null ? "" : AppContext.git().remoteUrl());
        platformWarn.setText("远程在 " + target + " · 点我处理");
        platformWarn.setToolTipText(hint);
        platformWarn.setVisible(true);

        // 每个仓库只主动提示一次，避免反复弹窗
        String path = AppContext.repoPath();
        if (path != null && !path.equals(mismatchPromptedFor)) {
            mismatchPromptedFor = path;
            final String message = hint;
            javax.swing.SwingUtilities.invokeLater(() -> PlatformFixDialog.show(this, message));
        }
    }

    private void refreshStatus() {
        if (!AppContext.hasRepo()) {
            statusBranch.setText("未打开仓库");
            statusPath.setText("");
            return;
        }
        try {
            statusBranch.setText(AppContext.git().currentBranchDisplay());
        } catch (Exception e) {
            statusBranch.setText("未知分支");
        }
        statusPath.setText(Ui.truncate(AppContext.repoPath(), 80));
        statusPath.setToolTipText(AppContext.repoPath());
    }

    /**
     * 刷新状态栏中的 AI 指示灯：未配置时保持低调，不打扰正常 Git 操作。
     */
    /** 打开新手引导，完成后记住状态，不再自动弹出。 */
    public void showGuide() {
        java.util.List<com.gitui.ui.components.GuideOverlay.Step> steps =
                new java.util.ArrayList<com.gitui.ui.components.GuideOverlay.Step>();
        steps.add(new com.gitui.ui.components.GuideOverlay.Step("第一步 · 建一个自己的仓库",
                "项目不带演示仓库。到「仓库管理」点「初始化」选一个已有代码的文件夹，"
                        + "或「克隆仓库」粘贴远程地址。用令牌登录时，还会问你要不要在平台上建同名远程仓库。",
                navButtons.get(Screen.REPOS)));
        steps.add(new com.gitui.ui.components.GuideOverlay.Step("第二步 · 在工作区提交",
                "改完文件后回到「工作区」：勾选要提交的文件、点暂存、写一句说明就能提交。"
                        + "说明留空时点「整理说明」可以自动生成一条规范的提交信息。",
                navButtons.get(Screen.WORKTREE)));
        steps.add(new com.gitui.ui.components.GuideOverlay.Step("第三步 · 推到远程",
                "到「远程同步」点「推送」。如果顶栏出现「远程在 GitHub · 点我处理」，说明仓库地址和登录平台不一致，"
                        + "点它就能改地址或换账号登录。",
                navButtons.get(Screen.REMOTE)));
        steps.add(new com.gitui.ui.components.GuideOverlay.Step("第四步 · 版本回退",
                "「提交历史」里能看到每一次提交和文件差异；需要撤回时用「回退到此版本」，"
                        + "会把工作区回到那次提交的状态。",
                navButtons.get(Screen.HISTORY)));
        steps.add(new com.gitui.ui.components.GuideOverlay.Step("第五步 · 写一份像样的 README",
                "「README 编辑器」左边写 Markdown、右边实时预览；工具栏能插入表格与图片，"
                        + "「署名 GitUI」还可以在文末加一行说明。",
                navButtons.get(Screen.README)));
        com.gitui.ui.components.GuideOverlay.show(this, steps, () ->
                com.gitui.data.Db.putSetting("guide.done", "true"));
    }

    public void refreshAiChrome() {
        aiLabel.setText("本地助手 · 就绪");
        aiLabel.setForeground(Theme.SUCCESS);
        aiLabel.setToolTipText("提交说明与 README 整理均在本地完成，不联网、不消耗额度");
    }

    public void toast(String message, FrameOverlay.ToastType type) {
        overlay.toast(message, type);
    }

    public void beginTask(String text) {
        SwingUtilities.invokeLater(() -> {
            taskCount++;
            taskLabel.setText("任务执行中 · " + text);
            taskSpinner.setRunning(true);
            cancelTaskButton.setVisible(true);
        });
    }

    public void endTask() {
        SwingUtilities.invokeLater(() -> {
            taskCount = Math.max(0, taskCount - 1);
            if (taskCount == 0) {
                taskLabel.setText("");
                taskSpinner.setRunning(false);
                cancelTaskButton.setVisible(false);
            }
        });
    }

    private void updateClock() {
        clockLabel.setText(new SimpleDateFormat("MM-dd HH:mm").format(new Date()));
    }

    /** 由代码切换到某个功能页（引导、错误提示里的快捷跳转）。 */
    public void openScreen(Screen screen) {
        NavButton button = navButtons.get(screen);
        if (button != null) {
            button.doClick();
        }
    }

    public void logout() {
        if (!Ui.confirm(this, "退出登录", "确定退出当前账号吗？\n本地仓库中的文件不会受到影响。")) {
            return;
        }
        AppContext.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }

    static Image buildAppIcon() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.ACCENT, Color.WHITE, 0.3f),
                64, 64, Theme.derive(Theme.ACCENT, 0.66f)));
        g2.fillRoundRect(4, 4, 56, 56, 18, 18);
        VectorIcons.paint(g2, VectorIcons.Kind.GIT, 14, 14, 36, Color.WHITE);
        g2.dispose();
        return image;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Ui.setupLookAndFeel();
            new MainFrame().setVisible(true);
        });
    }
}
