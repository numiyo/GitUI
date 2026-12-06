package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.CommitInfo;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.ui.components.CommitChart;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.IconBadge;
import com.gitui.ui.components.LogoMark;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.StatCard;
import com.gitui.ui.components.SakuraMascot;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 仪表盘：仓库概览、近七日提交、作者贡献与最近提交。
 */
public class DashboardPanel extends JPanel implements ScreenPanel {

    private final JLabel greeting = Ui.title("你好", 22);
    private final JLabel dateLabel = Ui.sub("");
    private final CardLayout cards = new CardLayout();
    private final JPanel host = new JPanel(cards);

    private final StatCard commitCard = new StatCard("提交总数", VectorIcons.Kind.HISTORY,
            Theme.ACCENT, "01");
    private final StatCard branchCard = new StatCard("本地分支", VectorIcons.Kind.BRANCH,
            Theme.ACCENTS[1], "02");
    private final StatCard tagCard = new StatCard("标签数量", VectorIcons.Kind.TAG,
            Theme.ACCENTS[2], "03");
    private final StatCard changeCard = new StatCard("工作区变更", VectorIcons.Kind.WORKTREE,
            Theme.WARNING, "04");
    private final CommitChart chart = new CommitChart();
    private final JPanel authorsBox = new JPanel();
    private final DefaultTableModel recentModel = new DefaultTableModel(
            new String[]{"提交说明", "作者", "时间"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable recentTable = new JTable(recentModel);

    private boolean loading;

    public DashboardPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));

        add(buildHeader(), BorderLayout.NORTH);
        host.setOpaque(false);
        host.add(buildOnboard(), "onboard");
        host.add(buildMain(), "main");
        add(host, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.X_AXIS));
        SakuraMascot mascot = new SakuraMascot(48);
        mascot.setAlignmentY(Component.CENTER_ALIGNMENT);
        texts.add(mascot);
        texts.add(Box.createHorizontalStrut(10));
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        greeting.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(greeting);
        copy.add(Box.createVerticalStrut(4));
        copy.add(dateLabel);
        texts.add(copy);
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton refresh = new PillButton("刷新数据", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> refresh(true));
        PillButton repos = new PillButton("仓库管理", VectorIcons.Kind.REPO, PillButton.Style.SOFT);
        repos.addActionListener(e -> navigate(MainFrame.Screen.REPOS));
        actions.add(refresh);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(repos);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildOnboard() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);

        GlassPanel card = new GlassPanel();
        card.radius(22).tint(24);
        card.setBorder(new EmptyBorder(30, 40, 30, 40));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        LogoMark logo = new LogoMark(58);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(logo);
        content.add(Box.createVerticalStrut(16));

        JLabel title = Ui.title("欢迎使用 GitUI", 22);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(8));

        JLabel desc = Ui.label("<html><div style='width:470px;text-align:center;line-height:1.6'>"
                + "打开一个已有的 Git 仓库，或初始化、克隆新仓库，"
                + "即可可视化地完成提交、分支、合并、回退与远程同步。</div></html>",
                12, Font.PLAIN, Theme.SUBTEXT);
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(desc);
        content.add(Box.createVerticalStrut(22));

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        PillButton open = new PillButton("打开本地仓库", VectorIcons.Kind.FOLDER, PillButton.Style.PRIMARY);
        open.addActionListener(e -> navigate(MainFrame.Screen.REPOS));
        PillButton init = new PillButton("初始化仓库", VectorIcons.Kind.PLUS, PillButton.Style.SOFT);
        init.addActionListener(e -> navigate(MainFrame.Screen.REPOS));
        PillButton clone = new PillButton("克隆远程仓库", VectorIcons.Kind.DOWNLOAD, PillButton.Style.GHOST);
        clone.addActionListener(e -> navigate(MainFrame.Screen.REPOS));
        buttons.add(open);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(init);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(clone);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(buttons);
        content.add(Box.createVerticalStrut(26));

        JPanel features = new JPanel(new GridLayout(1, 3, 16, 0));
        features.setOpaque(false);
        features.add(onboardFeature(VectorIcons.Kind.HISTORY, "提交图谱", "泳道式历史可视化"));
        features.add(onboardFeature(VectorIcons.Kind.LOCK, "加密凭据", "AES-GCM 本地保险箱"));
        features.add(onboardFeature(VectorIcons.Kind.LOG, "操作日志", "每一步都有迹可循"));
        features.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(features);

        card.add(content, BorderLayout.CENTER);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.CENTER;
        wrap.add(card, c);
        return wrap;
    }

    private JPanel onboardFeature(VectorIcons.Kind kind, String title, String desc) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        IconBadge badge = new IconBadge(kind, 34);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(badge);
        panel.add(Box.createVerticalStrut(8));
        JLabel t = Ui.strong(title);
        t.setFont(Theme.font(12));
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(t);
        panel.add(Box.createVerticalStrut(3));
        JLabel d = Ui.muted(desc);
        d.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(d);
        return panel;
    }

    private JPanel buildMain() {
        JPanel main = new JPanel(new GridBagLayout());
        main.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.add(commitCard);
        stats.add(branchCard);
        stats.add(tagCard);
        stats.add(changeCard);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 14, 0);
        main.add(stats, c);

        JPanel mid = new JPanel(new GridLayout(1, 2, 14, 0));
        mid.setOpaque(false);
        mid.add(buildChartCard());
        mid.add(buildAuthorsCard());
        c.gridy = 1;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.insets = new Insets(0, 0, 14, 0);
        main.add(mid, c);

        JPanel recent = buildRecentCard();
        c.gridy = 2;
        c.weighty = 0;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, 0, 0);
        main.add(recent, c);

        JScrollPane scroll = Ui.scroll(main);
        scroll.setOpaque(false);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(scroll, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel buildChartCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(16).tint(20);
        card.setBorder(new EmptyBorder(16, 18, 12, 18));
        card.add(Ui.cardHeader("近七日提交", "按提交日期统计最近活动"), BorderLayout.NORTH);

        JPanel chartWrap = new JPanel(new BorderLayout());
        chartWrap.setOpaque(false);
        chartWrap.add(chart, BorderLayout.CENTER);
        card.add(chartWrap, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAuthorsCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(16).tint(20);
        card.setBorder(new EmptyBorder(16, 18, 14, 18));
        card.add(Ui.cardHeader("作者贡献", "Top 5 · 按提交数量排序"), BorderLayout.NORTH);

        authorsBox.setOpaque(false);
        authorsBox.setLayout(new BoxLayout(authorsBox, BoxLayout.Y_AXIS));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(authorsBox, BorderLayout.NORTH);
        card.add(wrap, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRecentCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(16).tint(20);
        card.setBorder(new EmptyBorder(16, 18, 12, 18));

        PillButton all = new PillButton("查看全部", VectorIcons.Kind.CHEVRON_RIGHT, PillButton.Style.GHOST);
        all.addActionListener(e -> navigate(MainFrame.Screen.HISTORY));
        card.add(Ui.cardHeader("最近提交", "当前分支的最新记录", all), BorderLayout.NORTH);

        Ui.styleTable(recentTable);
        recentTable.setRowHeight(32);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(520);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        recentTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    navigate(MainFrame.Screen.HISTORY);
                }
            }
        });
        card.add(Ui.scroll(recentTable), BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(0, 236));
        return card;
    }

    private void navigate(MainFrame.Screen screen) {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.navigate(screen);
        }
    }

    @Override
    public void onShow() {
        Account account = AppContext.account();
        String name = account == null ? "访客" : account.isGuest() ? "访客" : account.getUsername();
        greeting.setText(greetWord() + "，" + name);
        dateLabel.setText(new java.text.SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(new Date())
                + (AppContext.hasRepo() ? " · " + AppContext.repoName() : " · 尚未打开仓库"));
        if (!AppContext.hasRepo()) {
            cards.show(host, "onboard");
            return;
        }
        cards.show(host, "main");
        refresh(false);
    }

    private void refresh(boolean force) {
        if (loading) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        loading = true;
        TaskRunner.run("刷新仪表盘", this, () -> {
            GitService.RepoSummary summary = service.summary();
            List<CommitInfo> commits = service.log(200, null);
            return new DashboardData(service, summary, commits);
        }, data -> {
            loading = false;
            if (data == null || data.service != AppContext.git()) {
                return;
            }
            apply(data);
        }, error -> {
            loading = false;
            if (force) {
                Ui.error(this, "刷新失败", error.getMessage());
            }
        });
    }

    private void apply(DashboardData data) {
        GitService.RepoSummary summary = data.summary;
        commitCard.setValue(String.valueOf(summary.commitCount));
        commitCard.setHint(summary.commitsTruncated ? "仅统计最近 5000 条" : "完整历史提交");
        branchCard.setValue(String.valueOf(summary.localBranches));
        branchCard.setHint(summary.remoteBranches + " 个远程分支");
        tagCard.setValue(String.valueOf(summary.tags));
        tagCard.setHint("用于标记发布版本");
        changeCard.setValue(String.valueOf(summary.changes));
        changeCard.setHint(summary.changes == 0 ? "工作区干净" : "前往「工作区」处理");

        fillChart(data.commits);
        fillAuthors(data.commits);
        fillRecent(data.commits);
    }

    private void fillChart(List<CommitInfo> commits) {
        LocalDate today = LocalDate.now();
        int[] counts = new int[7];
        for (CommitInfo commit : commits) {
            if (commit.getTime() == null) {
                continue;
            }
            LocalDate day = commit.getTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            long diff = ChronoUnit.DAYS.between(day, today);
            if (diff >= 0 && diff < 7) {
                counts[6 - (int) diff]++;
            }
        }
        String[] labels = new String[7];
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("M/d");
        for (int i = 0; i < 7; i++) {
            labels[i] = i == 6 ? "今天" : today.minusDays(6 - i).format(formatter);
        }
        chart.setData(counts, labels);
    }

    private void fillAuthors(List<CommitInfo> commits) {
        authorsBox.removeAll();
        Map<String, Long> counts = commits.stream()
                .map(c -> c.getAuthor() == null || c.getAuthor().isEmpty() ? "未知作者" : c.getAuthor())
                .collect(Collectors.groupingBy(a -> a, Collectors.counting()));
        List<Map.Entry<String, Long>> top = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(5)
                .collect(Collectors.toList());
        if (top.isEmpty()) {
            JLabel empty = Ui.muted("暂无提交记录");
            empty.setBorder(new EmptyBorder(14, 4, 0, 0));
            authorsBox.add(empty);
        } else {
            long max = top.get(0).getValue();
            for (int i = 0; i < top.size(); i++) {
                Map.Entry<String, Long> entry = top.get(i);
                authorsBox.add(authorRow(entry.getKey(), entry.getValue(), max));
                if (i < top.size() - 1) {
                    authorsBox.add(Box.createVerticalStrut(12));
                }
            }
        }
        authorsBox.revalidate();
        authorsBox.repaint();
    }

    private JPanel authorRow(String author, long count, long max) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel name = Ui.label(Ui.truncate(author, 14), 12, Font.PLAIN, Theme.TEXT);
        name.setPreferredSize(new Dimension(110, 18));
        row.add(name, BorderLayout.WEST);

        final float ratio = max <= 0 ? 0f : count / (float) max;
        JComponent bar = new JComponent() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                int h = 6;
                int y = (getHeight() - h) / 2;
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fillRoundRect(0, y, getWidth(), h, h, h);
                int width = Math.max(6, Math.round((getWidth() - 1) * ratio));
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, y, width, h, h, h);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        row.add(bar, BorderLayout.CENTER);

        JLabel value = Ui.label(count + " 次", 10, Font.PLAIN, Theme.SUBTEXT);
        value.setPreferredSize(new Dimension(48, 18));
        value.setHorizontalAlignment(JLabel.RIGHT);
        row.add(value, BorderLayout.EAST);
        return row;
    }

    private void fillRecent(List<CommitInfo> commits) {
        recentModel.setRowCount(0);
        int limit = Math.min(6, commits.size());
        for (int i = 0; i < limit; i++) {
            CommitInfo commit = commits.get(i);
            String subject = commit.getSubject() == null || commit.getSubject().isEmpty()
                    ? commit.getShortHash() : commit.getSubject();
            recentModel.addRow(new Object[]{subject, commit.getAuthor(),
                    Ui.formatDate(commit.getTime(), "MM-dd HH:mm")});
        }
    }

    private String greetWord() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 6) {
            return "凌晨好";
        }
        if (hour < 12) {
            return "早上好";
        }
        if (hour < 14) {
            return "中午好";
        }
        if (hour < 18) {
            return "下午好";
        }
        return "晚上好";
    }

    private static final class DashboardData {
        final GitService service;
        final GitService.RepoSummary summary;
        final List<CommitInfo> commits;

        DashboardData(GitService service, GitService.RepoSummary summary, List<CommitInfo> commits) {
            this.service = service;
            this.summary = summary;
            this.commits = commits == null ? new ArrayList<>() : commits;
        }
    }
}
