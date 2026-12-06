package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.RecentRepoStore;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.IconBadge;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.UiProgressMonitor;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;

/**
 * 仓库管理：打开 / 初始化 / 克隆仓库，以及最近记录。
 */
public class RepoPanel extends JPanel implements ScreenPanel {

    private final CardLayout currentCards = new CardLayout();
    private final JPanel currentHost = new JPanel(currentCards);

    private final JLabel repoName = Ui.title("", 18);
    private final JLabel repoPath = Ui.muted("");
    private final JLabel branchValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);
    private final JLabel remoteValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);
    private final JLabel commitValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);
    private final JLabel changeValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);

    private final DefaultTableModel recentModel = new DefaultTableModel(
            new String[]{"仓库", "路径", "最近打开"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable recentTable = new JTable(recentModel);

    public RepoPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(buildCurrentCard(), BorderLayout.NORTH);
        body.add(buildRecentCard(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("仓库管理", 22));
        texts.add(Box.createVerticalStrut(4));
        texts.add(Ui.sub("打开本地仓库，或从 GitHub / Gitee 克隆新项目"));
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton open = new PillButton("打开仓库", VectorIcons.Kind.FOLDER, PillButton.Style.PRIMARY);
        open.addActionListener(e -> openDialog());
        PillButton init = new PillButton("初始化", VectorIcons.Kind.PLUS, PillButton.Style.SOFT);
        init.addActionListener(e -> initDialog());
        PillButton clone = new PillButton("克隆仓库", VectorIcons.Kind.DOWNLOAD, PillButton.Style.SOFT);
        clone.addActionListener(e -> cloneDialog());
        actions.add(open);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(init);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(clone);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCurrentCard() {
        currentHost.setOpaque(false);

        JPanel empty = new JPanel(new BorderLayout());
        empty.setOpaque(false);
        empty.add(Ui.emptyState(VectorIcons.Kind.REPO, "尚未打开仓库",
                "点击右上角「打开仓库」「初始化」或「克隆仓库」开始。", null), BorderLayout.CENTER);
        currentHost.add(empty, "empty");

        GlassPanel card = new GlassPanel(new BorderLayout(0, 14));
        card.radius(18).tint(22);
        card.setBorder(new EmptyBorder(18, 22, 16, 22));

        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        IconBadge badge = new IconBadge(VectorIcons.Kind.REPO, 46);
        top.add(badge, BorderLayout.WEST);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        repoName.setAlignmentX(Component.LEFT_ALIGNMENT);
        repoPath.setAlignmentX(Component.LEFT_ALIGNMENT);
        names.add(repoName);
        names.add(Box.createVerticalStrut(4));
        names.add(repoPath);
        top.add(names, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton reveal = new PillButton("打开目录", VectorIcons.Kind.FOLDER, PillButton.Style.GHOST);
        reveal.addActionListener(e -> revealInExplorer());
        PillButton close = new PillButton("关闭仓库", VectorIcons.Kind.CLOSE, PillButton.Style.DANGER);
        close.addActionListener(e -> closeRepo());
        actions.add(reveal);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(close);
        top.add(actions, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(1, 4, 16, 0));
        info.setOpaque(false);
        info.add(infoCell(VectorIcons.Kind.BRANCH, "当前分支", branchValue));
        info.add(infoCell(VectorIcons.Kind.REMOTE, "远程地址", remoteValue));
        info.add(infoCell(VectorIcons.Kind.HISTORY, "提交数量", commitValue));
        info.add(infoCell(VectorIcons.Kind.WORKTREE, "待处理变更", changeValue));
        card.add(info, BorderLayout.CENTER);

        currentHost.add(card, "repo");

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setPreferredSize(new Dimension(0, 168));
        wrap.add(currentHost, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel infoCell(VectorIcons.Kind kind, String title, JLabel value) {
        JPanel cell = new JPanel();
        cell.setOpaque(false);
        cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));

        JPanel labelRow = new JPanel();
        labelRow.setOpaque(false);
        labelRow.setLayout(new BoxLayout(labelRow, BoxLayout.X_AXIS));
        labelRow.add(new JLabel(VectorIcons.icon(kind, 12, Theme.MUTED)));
        labelRow.add(Box.createHorizontalStrut(6));
        JLabel caption = Ui.muted(title);
        labelRow.add(caption);
        labelRow.add(Box.createHorizontalGlue());
        labelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        cell.add(labelRow);
        cell.add(Box.createVerticalStrut(5));
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        cell.add(value);
        return cell;
    }

    private JPanel buildRecentCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 12, 20));

        PillButton remove = new PillButton("移除记录", VectorIcons.Kind.TRASH, PillButton.Style.GHOST);
        remove.addActionListener(e -> removeRecent());
        card.add(Ui.cardHeader("最近打开", "双击记录可快速打开对应仓库", remove), BorderLayout.NORTH);

        Ui.styleTable(recentTable);
        recentTable.setRowHeight(40);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(180);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(540);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        recentTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && recentTable.getSelectedRow() >= 0) {
                    int row = recentTable.convertRowIndexToModel(recentTable.getSelectedRow());
                    String path = String.valueOf(recentModel.getValueAt(row, 1));
                    openPath(new File(path));
                }
            }
        });
        card.add(Ui.scroll(recentTable), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        refreshAll();
    }

    private void refreshAll() {
        recentModel.setRowCount(0);
        List<RecentRepoStore.RecentRepo> recents = RecentRepoStore.list(12);
        for (RecentRepoStore.RecentRepo recent : recents) {
            recentModel.addRow(new Object[]{recent.getName(),
                    recent.getPath(), Ui.formatDate(recent.getLastOpened(), "yyyy-MM-dd HH:mm")});
        }

        if (!AppContext.hasRepo()) {
            currentCards.show(currentHost, "empty");
            return;
        }
        currentCards.show(currentHost, "repo");
        repoName.setText(AppContext.repoName());
        repoPath.setText(AppContext.repoPath());
        repoPath.setToolTipText(AppContext.repoPath());
        branchValue.setText(safeBranch());
        loadSummary();
    }

    private String safeBranch() {
        try {
            return AppContext.git() == null ? "—" : AppContext.git().currentBranchDisplay();
        } catch (Exception e) {
            return "—";
        }
    }

    private void loadSummary() {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("刷新仓库信息", this, () -> {
            GitService.RepoSummary summary = service.summary();
            return new Object[]{service, summary};
        }, value -> {
            Object[] pair = (Object[]) value;
            if (pair[0] != AppContext.git()) {
                return;
            }
            GitService.RepoSummary summary = (GitService.RepoSummary) pair[1];
            branchValue.setText(summary.branch);
            remoteValue.setText(summary.remoteUrl == null || summary.remoteUrl.isEmpty()
                    ? "未配置" : Ui.truncate(summary.remoteUrl, 34));
            remoteValue.setToolTipText(summary.remoteUrl);
            commitValue.setText(summary.commitCount + " 次");
            changeValue.setText(summary.changes + " 项");
            changeValue.setForeground(summary.changes == 0 ? Theme.SUCCESS : Theme.WARNING);
        }, error -> AppContext.toast(error.getMessage(), false));
    }

    private void openDialog() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择 Git 仓库目录");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (AppContext.repoDir() != null) {
            chooser.setCurrentDirectory(AppContext.repoDir().getParentFile());
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            openPath(chooser.getSelectedFile());
        }
    }

    private void openPath(File dir) {
        if (dir == null || !dir.exists()) {
            AppContext.toast("目录不存在：" + (dir == null ? "" : dir.getAbsolutePath()), false);
            return;
        }
        if (GitService.isRepository(dir)) {
            TaskRunner.runScoped("打开仓库", this, dir.getAbsolutePath(),
                    () -> GitService.open(dir, AppContext.account()),
                    service -> {
                        AppContext.openRepository(dir, service);
                        refreshAll();
                        AppContext.toast("已打开仓库：" + dir.getName(), true);
                        navigateDashboard();
                    });
        } else if (Ui.confirm(this, "初始化仓库",
                "该目录不是 Git 仓库：\n" + dir.getAbsolutePath() + "\n\n是否在此初始化？")) {
            initPath(dir);
        }
    }

    private void initDialog() {
        JTextField path = Ui.textField("目标目录，例如 D:\\Projects\\MyRepo");
        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        input.setPreferredSize(new Dimension(440, 34));
        input.add(path, BorderLayout.CENTER);
        PillButton browse = new PillButton("浏览", VectorIcons.Kind.FOLDER, PillButton.Style.SOFT);
        browse.addActionListener(e -> chooseDirectory(path));
        input.add(browse, BorderLayout.EAST);

        Object[] message = {Ui.muted("在指定目录创建新的 Git 仓库（.git）"), input};
        int result = JOptionPane.showConfirmDialog(this, message, "初始化仓库",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        String value = path.getText().trim();
        if (value.isEmpty()) {
            AppContext.toast("请填写目标目录", false);
            return;
        }
        initPath(new File(value));
    }

    private void initPath(File dir) {
        TaskRunner.runScoped("初始化仓库", this, dir.getAbsolutePath(),
                () -> GitService.init(dir, AppContext.account()),
                service -> {
                    AppContext.openRepository(dir, service);
                    refreshAll();
                    AppContext.toast("仓库已初始化：" + dir.getName(), true);
                    navigateDashboard();
                    offerRemoteCreation(dir);
                });
    }

    /** 初始化后询问是否在登录平台建一个同名仓库，并推送首个提交。 */
    private void offerRemoteCreation(File dir) {
        com.gitui.data.Account account = AppContext.account();
        if (!com.gitui.core.RemoteRepoApi.supported(account)) {
            return;
        }
        String platform = account.getPlatform();
        if (!Ui.confirm(this, "创建远程仓库",
                "是否在 " + platform + " 创建同名仓库「" + dir.getName() + "」，"
                        + "并把当前内容作为首个提交推上去？")) {
            return;
        }
        Object[] options = {"私有仓库", "公开仓库"};
        int pick = javax.swing.JOptionPane.showOptionDialog(this,
                "远程仓库的可见性：" + System.lineSeparator() + System.lineSeparator()
                        + "私有：只有你自己能看到" + System.lineSeparator()
                        + "公开：所有人都能看到代码",
                "选择可见性", javax.swing.JOptionPane.DEFAULT_OPTION,
                javax.swing.JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (pick < 0) {
            return;
        }
        final boolean priv = pick == 0;
        TaskRunner.run("创建远程仓库", this, () -> {
            String url = com.gitui.core.RemoteRepoApi.ensure(account, dir.getName(), priv);
            GitService git = AppContext.git();
            git.setRemoteUrl(url);
            if (git.commitCount() == 0) {
                File readme = new File(dir, "README.md");
                if (!readme.isFile()) {
                    java.nio.file.Files.write(readme.toPath(),
                            ("# " + dir.getName() + System.lineSeparator()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                git.stageAll();
                git.commit("chore: 初始化仓库", false);
            }
            git.push(false, null);
            return url;
        }, url -> {
            AppContext.toast("远程仓库已就绪：" + url, true);
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.refreshRepoChrome();
            }
            refreshAll();
        }, error -> Ui.error(this, "创建远程仓库失败", error.getMessage()));
    }

    private void cloneDialog() {
        JTextField url = Ui.textField("https://github.com/user/repo.git 或 git@gitee.com:user/repo.git");
        JTextField target = Ui.textField("克隆到本地的目标文件夹");

        JPanel targetRow = new JPanel(new BorderLayout(8, 0));
        targetRow.setOpaque(false);
        targetRow.add(target, BorderLayout.CENTER);
        PillButton browse = new PillButton("浏览", VectorIcons.Kind.FOLDER, PillButton.Style.SOFT);
        browse.addActionListener(e -> chooseDirectory(target));
        targetRow.add(browse, BorderLayout.EAST);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(460, 150));
        JLabel urlLabel = Ui.muted("远程仓库地址");
        urlLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        url.setAlignmentX(Component.LEFT_ALIGNMENT);
        url.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        targetRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        targetRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel targetLabel = Ui.muted("目标文件夹");
        targetLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel hint = Ui.label("<html><div style='width:440px'>HTTPS 地址使用登录令牌认证；"
                + "SSH 地址（git@...）使用登录时配置的私钥。</div></html>", 10, Font.PLAIN, Theme.MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(urlLabel);
        form.add(Box.createVerticalStrut(5));
        form.add(url);
        form.add(Box.createVerticalStrut(12));
        form.add(targetLabel);
        form.add(Box.createVerticalStrut(5));
        form.add(targetRow);
        form.add(Box.createVerticalStrut(9));
        form.add(hint);

        int result = JOptionPane.showConfirmDialog(this, form, "克隆远程仓库",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        String urlValue = url.getText().trim();
        String targetValue = target.getText().trim();
        if (urlValue.isEmpty() || targetValue.isEmpty()) {
            AppContext.toast("请填写仓库地址与目标文件夹", false);
            return;
        }
        File dir = new File(targetValue);
        TaskRunner.runScoped("克隆仓库", this, dir.getAbsolutePath(),
                () -> GitService.cloneRepository(urlValue, dir, AppContext.account(),
                        new UiProgressMonitor()),
                service -> {
                    AppContext.openRepository(dir, service);
                    refreshAll();
                    AppContext.toast("克隆完成：" + dir.getName(), true);
                    navigateDashboard();
                });
    }

    private void chooseDirectory(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择文件夹");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        File current = new File(target.getText().trim());
        if (current.isDirectory()) {
            chooser.setCurrentDirectory(current);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void removeRecent() {
        int row = recentTable.getSelectedRow();
        if (row < 0) {
            AppContext.toast("请先选择一条最近记录", false);
            return;
        }
        int modelRow = recentTable.convertRowIndexToModel(row);
        String path = String.valueOf(recentModel.getValueAt(modelRow, 1));
        RecentRepoStore.remove(path);
        refreshAll();
        AppContext.toast("已移除最近记录", true);
    }

    private void closeRepo() {
        if (!Ui.confirm(this, "关闭仓库", "关闭当前仓库不会修改任何文件，确定继续吗？")) {
            return;
        }
        AppContext.closeRepository();
        refreshAll();
        AppContext.toastInfo("已关闭当前仓库");
    }

    private void revealInExplorer() {
        if (AppContext.repoDir() == null) {
            return;
        }
        try {
            Desktop.getDesktop().open(AppContext.repoDir());
        } catch (Exception e) {
            AppContext.toast("无法打开文件管理器：" + e.getMessage(), false);
        }
    }

    private void navigateDashboard() {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.navigate(MainFrame.Screen.DASHBOARD);
        }
    }
}
