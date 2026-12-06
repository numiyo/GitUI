package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.OperationLogger;
import com.gitui.data.LogEntry;
import com.gitui.data.LogStore;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 操作日志：关键词 / 结果筛选、明细查看与 CSV 导出。
 */
public class LogsPanel extends JPanel implements ScreenPanel {

    private final JLabel summaryLabel = Ui.muted("");
    private final JTextField searchField = Ui.textField("搜索操作、详情、仓库或账号");
    private final JComboBox<String> resultFilter = Ui.comboBox(new String[]{"全部结果", "仅成功", "仅失败"});
    private final JComboBox<String> limitFilter = Ui.comboBox(new String[]{
            "最近 100 条", "最近 300 条", "最近 1000 条"});

    private final DefaultTableModel logModel = new DefaultTableModel(
            new String[]{"时间", "操作", "详情", "结果", "耗时", "账号", "仓库"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable logTable = new JTable(logModel);

    private List<LogEntry> allEntries = new ArrayList<>();
    private List<LogEntry> visibleEntries = new ArrayList<>();

    public LogsPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(buildFilterCard(), BorderLayout.NORTH);
        body.add(buildTableCard(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("操作日志", 22));
        texts.add(Box.createVerticalStrut(4));
        texts.add(Ui.sub("记录每一次 Git 操作，同时写入 H2 数据库与 logs/operations.log"));
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton refresh = new PillButton("刷新", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> reload());
        PillButton export = new PillButton("导出 CSV", VectorIcons.Kind.EXPORT, PillButton.Style.SOFT);
        export.addActionListener(e -> exportCsv());
        PillButton clear = new PillButton("清空日志", VectorIcons.Kind.TRASH, PillButton.Style.DANGER);
        clear.addActionListener(e -> clearLogs());
        actions.add(refresh);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(export);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(clear);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFilterCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(12, 0));
        card.radius(14).tint(18);
        card.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        searchField.setPreferredSize(new Dimension(270, 32));
        searchField.setMaximumSize(new Dimension(320, 32));
        searchField.setAlignmentY(Component.CENTER_ALIGNMENT);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        resultFilter.setPreferredSize(new Dimension(126, 32));
        resultFilter.setMaximumSize(new Dimension(126, 32));
        resultFilter.addActionListener(e -> applyFilter());
        limitFilter.setPreferredSize(new Dimension(136, 32));
        limitFilter.setMaximumSize(new Dimension(136, 32));
        limitFilter.addActionListener(e -> reload());

        left.add(searchField);
        left.add(Box.createHorizontalStrut(10));
        left.add(resultFilter);
        left.add(Box.createHorizontalStrut(10));
        left.add(limitFilter);
        left.add(Box.createHorizontalStrut(14));
        left.add(summaryLabel);
        left.add(Box.createHorizontalGlue());
        card.add(left, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTableCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 12, 20));
        card.add(Ui.cardHeader("日志明细", "双击任意记录查看完整信息"), BorderLayout.NORTH);

        Ui.styleTable(logTable);
        logTable.setRowHeight(34);
        logTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        logTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        logTable.getColumnModel().getColumn(2).setPreferredWidth(360);
        logTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        logTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        logTable.getColumnModel().getColumn(5).setPreferredWidth(130);
        logTable.getColumnModel().getColumn(6).setPreferredWidth(220);
        logTable.getColumnModel().getColumn(3).setCellRenderer(new ResultRenderer());
        logTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && logTable.getSelectedRow() >= 0) {
                    showDetail();
                }
            }
        });
        card.add(Ui.scroll(logTable), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        reload();
    }

    private int limit() {
        int index = limitFilter.getSelectedIndex();
        if (index == 1) {
            return 300;
        }
        if (index == 2) {
            return 1000;
        }
        return 100;
    }

    private void reload() {
        allEntries = LogStore.listRecent(limit());
        applyFilter();
    }

    private void applyFilter() {
        String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
        int resultIndex = resultFilter.getSelectedIndex();

        visibleEntries = allEntries.stream()
                .filter(entry -> {
                    if (keyword.isEmpty()) {
                        return true;
                    }
                    return contains(entry.getAction(), keyword)
                            || contains(entry.getDetail(), keyword)
                            || contains(entry.getRepo(), keyword)
                            || contains(entry.getAccount(), keyword);
                })
                .filter(entry -> {
                    if (resultIndex == 1) {
                        return entry.isSuccess();
                    }
                    if (resultIndex == 2) {
                        return !entry.isSuccess();
                    }
                    return true;
                })
                .collect(Collectors.toList());

        logModel.setRowCount(0);
        for (LogEntry entry : visibleEntries) {
            logModel.addRow(new Object[]{
                    Ui.formatDate(entry.getTime(), "MM-dd HH:mm:ss"),
                    entry.getAction(),
                    Ui.truncate(entry.getDetail(), 120),
                    entry.isSuccess() ? "成功" : "失败",
                    entry.getDurationMs() > 0 ? entry.getDurationMs() + " ms" : "—",
                    entry.getAccount(),
                    entry.getRepo()
            });
        }
        long success = visibleEntries.stream().filter(LogEntry::isSuccess).count();
        long failed = visibleEntries.size() - success;
        summaryLabel.setText("显示 " + visibleEntries.size() + " / " + allEntries.size()
                + " 条 · 成功 " + success + " · 失败 " + failed);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private void showDetail() {
        int row = logTable.getSelectedRow();
        if (row < 0 || row >= visibleEntries.size()) {
            return;
        }
        LogEntry entry = visibleEntries.get(row);
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(Theme.font(12));
        Color detailSurface = Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2;
        area.setBackground(detailSurface);
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setText("时间：" + Ui.formatDate(entry.getTime(), "yyyy-MM-dd HH:mm:ss") + "\n"
                + "操作：" + entry.getAction() + "\n"
                + "结果：" + (entry.isSuccess() ? "成功" : "失败") + "\n"
                + "耗时：" + (entry.getDurationMs() > 0 ? entry.getDurationMs() + " ms" : "—") + "\n"
                + "账号：" + entry.getAccount() + "\n"
                + "仓库：" + entry.getRepo() + "\n\n"
                + "详情：\n" + (entry.getDetail() == null ? "" : entry.getDetail()));
        JScrollPane scroll = new JScrollPane(area);
        scroll.getViewport().setBackground(detailSurface);
        scroll.setPreferredSize(new Dimension(560, 280));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 26)));
        JOptionPane.showMessageDialog(this, scroll, "日志详情", JOptionPane.PLAIN_MESSAGE);
    }

    private void exportCsv() {
        if (visibleEntries.isEmpty()) {
            AppContext.toast("当前筛选结果为空，无法导出", false);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出操作日志");
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm").format(new Date());
        chooser.setSelectedFile(new File("gitui-logs-" + stamp + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File target = chooser.getSelectedFile();
        final List<LogEntry> snapshot = new ArrayList<>(visibleEntries);
        TaskRunner.run("导出日志", this, () -> {
            StringBuilder builder = new StringBuilder("\uFEFF");
            builder.append("时间,操作,详情,结果,耗时(ms),账号,仓库\n");
            String content = snapshot.stream()
                    .map(entry -> String.join(",",
                            csv(Ui.formatDate(entry.getTime(), "yyyy-MM-dd HH:mm:ss")),
                            csv(entry.getAction()),
                            csv(entry.getDetail()),
                            csv(entry.isSuccess() ? "成功" : "失败"),
                            String.valueOf(entry.getDurationMs()),
                            csv(entry.getAccount()),
                            csv(entry.getRepo())))
                    .collect(Collectors.joining("\n"));
            builder.append(content);
            Files.write(target.toPath(), builder.toString().getBytes(StandardCharsets.UTF_8));
            OperationLogger.event("导出日志", target.getAbsolutePath() + " · " + snapshot.size() + " 条");
            return snapshot.size();
        }, count -> {
            AppContext.toast("已导出 " + count + " 条日志：" + target.getName(), true);
            reload();
        });
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"")
                || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private void clearLogs() {
        if (!Ui.confirm(this, "清空日志", "确定清空 H2 数据库中的操作日志吗？\n"
                + "logs/operations.log 文件不会被删除。")) {
            return;
        }
        LogStore.clear();
        reload();
        AppContext.toast("数据库中的操作日志已清空", true);
    }

    private static final class ResultRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setFont(Theme.font(12).deriveFont(Font.BOLD));
            String text = value == null ? "" : value.toString();
            if (selected) {
                setForeground(Color.WHITE);
            } else {
                setForeground("成功".equals(text) ? Theme.SUCCESS : Theme.DANGER);
            }
            return this;
        }
    }
}
