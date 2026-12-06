package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.BranchInfo;
import com.gitui.core.ChangedFile;
import com.gitui.core.CommitGraph;
import com.gitui.core.CommitInfo;
import com.gitui.core.GitService;
import com.gitui.ui.components.Badge;
import com.gitui.ui.components.CommitGraphView;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 提交历史：泳道提交图谱、提交详情、文件差异、版本回退与撤销。
 */
public class HistoryPanel extends JPanel implements ScreenPanel {

    private static final int ROW_HEIGHT = 40;
    private static Color darkSurface() { return Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK; }

    private final JLabel summaryLabel = Ui.sub("");
    private final JComboBox<String> refCombo = Ui.comboBox(new String[]{"HEAD（当前）"});
    private final List<String> refValues = new ArrayList<>();
    private boolean updatingRefs;

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[]{"提交说明", "作者", "时间", "引用"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(historyModel);
    private final CommitGraphView graphHeader = new CommitGraphView();

    private final CardLayout historyCards = new CardLayout();
    private final JPanel historyHost = new JPanel(historyCards);

    private final CardLayout detailCards = new CardLayout();
    private final JPanel detailHost = new JPanel(detailCards);

    private final JLabel subjectLabel = new JLabel();
    private final JLabel authorLabel = Ui.sub("");
    private final JLabel emailLabel = Ui.muted("");
    private final JLabel timeLabel = Ui.muted("");
    private final JLabel hashLabel = Ui.label("", 11, Font.PLAIN, Theme.SUBTEXT);
    private final JPanel refsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
    private final JTextArea messageArea = new JTextArea();
    private final JLabel filesCountLabel = Ui.muted("");

    private final DefaultTableModel fileModel = new DefaultTableModel(
            new String[]{"状态", "文件", "+", "−"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable filesTable = new JTable(fileModel);

    private final PillButton diffButton = new PillButton("查看文件差异", VectorIcons.Kind.DIFF, PillButton.Style.SOFT);
    private final PillButton revertButton = new PillButton("撤销提交", VectorIcons.Kind.UNDO, PillButton.Style.DANGER);
    private final PillButton resetButton = new PillButton("回退至此", VectorIcons.Kind.CLOCK, PillButton.Style.GHOST);

    private List<CommitInfo> commitList = new ArrayList<>();
    private List<ChangedFile> changedFiles = new ArrayList<>();
    private CommitInfo selectedCommit;
    private boolean loadingHistory;
    private int detailsToken;

    public HistoryPanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        refCombo.addActionListener(e -> {
            if (!updatingRefs) {
                reload(false);
            }
        });
        historyTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || loadingHistory) {
                return;
            }
            int row = historyTable.getSelectedRow();
            if (row < 0 || row >= commitList.size()) {
                clearDetails();
                return;
            }
            showCommit(commitList.get(row));
        });
        filesTable.getSelectionModel().addListSelectionListener(e -> updateFileActions());
        filesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showSelectedFileDiff();
                }
            }
        });
        diffButton.addActionListener(e -> showSelectedFileDiff());
        resetButton.addActionListener(e -> resetSelected());
        revertButton.addActionListener(e -> revertSelected());
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("提交历史", 22));
        texts.add(Box.createVerticalStrut(4));
        summaryLabel.setForeground(Theme.SUBTEXT);
        texts.add(summaryLabel);
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        JLabel filterLabel = Ui.muted("查看");
        refCombo.setPreferredSize(new Dimension(188, 34));
        refCombo.setMaximumSize(new Dimension(188, 34));
        PillButton refresh = new PillButton("刷新", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> reload(true));
        actions.add(filterLabel);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(refCombo);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(refresh);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 0.68;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 14);
        body.add(buildHistoryCard(), left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0.32;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        body.add(buildDetailsCard(), right);
        return body;
    }

    private JPanel buildHistoryCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("提交图谱", "双击或单击选择提交 · 左侧为泳道图"), BorderLayout.NORTH);

        Ui.styleTable(historyTable);
        historyTable.setRowHeight(ROW_HEIGHT);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(320);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(104);
        historyTable.getColumnModel().getColumn(2).setPreferredWidth(126);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        historyTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setFont(Theme.font(11));
                String text = value == null ? "" : value.toString();
                setForeground(selected ? Color.WHITE : text.isEmpty() ? Theme.MUTED : Theme.ACCENT);
                return this;
            }
        });

        JScrollPane scroll = Ui.scroll(historyTable);
        graphHeader.setTable(historyTable);
        scroll.setRowHeaderView(graphHeader);
        scroll.getRowHeader().setBackground(darkSurface());
        JLabel corner = new JLabel("图谱", SwingConstants.CENTER);
        corner.setOpaque(true);
        corner.setBackground(darkSurface());
        corner.setForeground(Theme.SUBTEXT);
        corner.setFont(Theme.font(11).deriveFont(Font.BOLD));
        corner.setPreferredSize(new Dimension(10, 36));
        corner.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 22)));
        scroll.setCorner(JScrollPane.UPPER_LEFT_CORNER, corner);

        historyHost.setOpaque(false);
        historyHost.add(scroll, "list");
        JPanel empty = Ui.emptyState(VectorIcons.Kind.HISTORY, "还没有任何提交",
                "完成第一次提交后，这里会展示完整的提交图谱", null);
        historyHost.add(empty, "empty");
        card.add(historyHost, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDetailsCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 18, 14, 18));
        card.add(Ui.cardHeader("提交详情", "变更文件与版本操作"), BorderLayout.NORTH);

        detailHost.setOpaque(false);
        detailHost.add(Ui.emptyState(VectorIcons.Kind.GIT, "未选择提交",
                "在左侧图谱中选择一条提交记录", null), "empty");
        detailHost.add(buildDetailsContent(), "detail");
        card.add(detailHost, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDetailsContent() {
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel summary = new JPanel();
        summary.setOpaque(false);
        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));

        subjectLabel.setFont(Theme.font(15).deriveFont(Font.BOLD));
        subjectLabel.setForeground(Theme.TEXT);
        subjectLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        authorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        timeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel hashRow = new JPanel();
        hashRow.setOpaque(false);
        hashRow.setLayout(new BoxLayout(hashRow, BoxLayout.X_AXIS));
        hashRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        PillButton copy = new PillButton("复制哈希", VectorIcons.Kind.COPY, PillButton.Style.GHOST);
        copy.addActionListener(e -> copyHash());
        hashRow.add(hashLabel);
        hashRow.add(Box.createHorizontalStrut(10));
        hashRow.add(copy);
        hashRow.add(Box.createHorizontalGlue());

        refsPanel.setOpaque(false);
        refsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        messageArea.setEditable(false);
        messageArea.setFont(Theme.font(12));
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setForeground(Theme.SUBTEXT);
        messageArea.setBackground(Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2);
        messageArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setPreferredSize(new Dimension(100, 92));
        messageScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        messageScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageScroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 22)));
        messageScroll.getViewport().setBackground(Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2);
        messageScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel filesHeader = new JPanel();
        filesHeader.setOpaque(false);
        filesHeader.setLayout(new BoxLayout(filesHeader, BoxLayout.X_AXIS));
        filesHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        filesHeader.add(Ui.strong("变更文件"));
        filesHeader.add(Box.createHorizontalStrut(8));
        filesHeader.add(filesCountLabel);
        filesHeader.add(Box.createHorizontalGlue());

        summary.add(subjectLabel);
        summary.add(Box.createVerticalStrut(8));
        summary.add(authorLabel);
        summary.add(Box.createVerticalStrut(2));
        summary.add(emailLabel);
        summary.add(Box.createVerticalStrut(2));
        summary.add(timeLabel);
        summary.add(Box.createVerticalStrut(8));
        summary.add(hashRow);
        summary.add(Box.createVerticalStrut(6));
        summary.add(refsPanel);
        summary.add(Box.createVerticalStrut(8));
        summary.add(messageScroll);
        summary.add(Box.createVerticalStrut(12));
        summary.add(filesHeader);
        content.add(summary, BorderLayout.NORTH);

        Ui.styleTable(filesTable);
        filesTable.setRowHeight(32);
        filesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        filesTable.getColumnModel().getColumn(0).setPreferredWidth(56);
        filesTable.getColumnModel().getColumn(1).setPreferredWidth(190);
        filesTable.getColumnModel().getColumn(2).setPreferredWidth(36);
        filesTable.getColumnModel().getColumn(3).setPreferredWidth(36);
        filesTable.setDefaultRenderer(Object.class, new FileStatusRenderer());
        content.add(Ui.scroll(filesTable), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        diffButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        diffButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JPanel lower = new JPanel();
        lower.setOpaque(false);
        lower.setLayout(new BoxLayout(lower, BoxLayout.X_AXIS));
        lower.setAlignmentX(Component.LEFT_ALIGNMENT);
        lower.add(resetButton);
        lower.add(Box.createHorizontalStrut(8));
        lower.add(revertButton);
        lower.add(Box.createHorizontalGlue());
        actions.add(diffButton);
        actions.add(Box.createVerticalStrut(8));
        actions.add(lower);
        content.add(actions, BorderLayout.SOUTH);

        diffButton.setEnabled(false);
        resetButton.setEnabled(false);
        revertButton.setEnabled(false);
        return content;
    }

    @Override
    public void onShow() {
        reload(true);
    }

    private void reload(boolean keepSelection) {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        final String startRef = selectedRef();
        final String previousHash = selectedCommit == null ? null : selectedCommit.getHash();
        loadingHistory = true;
        TaskRunner.run("加载提交历史", this, () -> {
            List<CommitInfo> commits = service.log(300, startRef);
            return new HistoryData(service, commits, service.branches(), startRef);
        }, data -> {
            if (data.service != AppContext.git()) {
                loadingHistory = false;
                return;
            }
            loadDataIntoTable(data, keepSelection ? previousHash : null);
        }, error -> {
            loadingHistory = false;
            AppContext.toast(error.getMessage(), false);
        });
    }

    private void loadDataIntoTable(HistoryData data, String keepHash) {
        commitList = data.commits;
        updateRefCombo(data.branches, data.startRef);
        historyModel.setRowCount(0);
        for (CommitInfo commit : commitList) {
            historyModel.addRow(new Object[]{
                    Ui.truncate(commit.getSubject(), 72),
                    commit.getAuthor(),
                    Ui.formatDate(commit.getTime(), "MM-dd HH:mm"),
                    Ui.truncate(joinRefs(commit.getRefs()), 48)});
        }
        graphHeader.setData(CommitGraph.layout(commitList), ROW_HEIGHT);
        int currentRow = -1;
        if (keepHash != null) {
            for (int i = 0; i < commitList.size(); i++) {
                if (keepHash.equals(commitList.get(i).getHash())) {
                    currentRow = i;
                    break;
                }
            }
        }
        if (currentRow < 0 && !commitList.isEmpty()) {
            currentRow = 0;
        }
        loadingHistory = false;
        String branch = currentBranch(data.branches);
        String refName = data.startRef == null ? "当前 HEAD" : data.startRef;
        summaryLabel.setText("共 " + commitList.size() + " 次提交 · 当前分支 "
                + (branch.isEmpty() ? "游离 HEAD" : branch) + " · 查看 " + refName);
        if (commitList.isEmpty()) {
            historyCards.show(historyHost, "empty");
            clearDetails();
            return;
        }
        historyCards.show(historyHost, "list");
        if (currentRow >= 0) {
            historyTable.setRowSelectionInterval(currentRow, currentRow);
            historyTable.scrollRectToVisible(historyTable.getCellRect(currentRow, 0, true));
        }
    }

    private void updateRefCombo(List<BranchInfo> branches, String selectedValue) {
        updatingRefs = true;
        try {
            refCombo.removeAllItems();
            refValues.clear();
            refValues.add(null);
            refCombo.addItem("HEAD（当前）");
            for (BranchInfo branch : branches) {
                if (branch.isRemote()) {
                    continue;
                }
                refValues.add(branch.getName());
                refCombo.addItem((branch.isCurrent() ? "● " : "") + branch.getName());
            }
            for (BranchInfo branch : branches) {
                if (!branch.isRemote()) {
                    continue;
                }
                refValues.add(branch.getName());
                refCombo.addItem(branch.getName());
            }
            int index = 0;
            for (int i = 0; i < refValues.size(); i++) {
                String value = refValues.get(i);
                if (selectedValue == null ? value == null : selectedValue.equals(value)) {
                    index = i;
                    break;
                }
            }
            refCombo.setSelectedIndex(index);
        } finally {
            updatingRefs = false;
        }
    }

    private String selectedRef() {
        int index = refCombo.getSelectedIndex();
        return index >= 0 && index < refValues.size() ? refValues.get(index) : null;
    }

    private String currentBranch(List<BranchInfo> branches) {
        for (BranchInfo branch : branches) {
            if (branch.isCurrent()) {
                return branch.getName();
            }
        }
        return "";
    }

    private String joinRefs(List<String> refs) {
        StringBuilder builder = new StringBuilder();
        for (String ref : refs) {
            if (builder.length() > 0) {
                builder.append(" · ");
            }
            builder.append(ref);
        }
        return builder.toString();
    }

    private void showCommit(CommitInfo commit) {
        if (commit == null) {
            clearDetails();
            return;
        }
        selectedCommit = commit;
        changedFiles = new ArrayList<>();
        detailsToken++;
        final int token = detailsToken;

        subjectLabel.setText("<html><body style='width:250px'>" + Ui.escape(commit.getSubject())
                + "</body></html>");
        authorLabel.setText("作者  " + safe(commit.getAuthor()));
        emailLabel.setText("邮箱  " + safe(commit.getEmail()));
        timeLabel.setText("时间  " + Ui.formatDate(commit.getTime(), "yyyy-MM-dd HH:mm:ss"));
        hashLabel.setText("提交  " + commit.getShortHash());
        hashLabel.setToolTipText(commit.getHash());
        messageArea.setText(commit.getMessage() == null ? "" : commit.getMessage().trim());
        messageArea.setCaretPosition(0);

        refsPanel.removeAll();
        if (commit.getRefs().isEmpty()) {
            refsPanel.add(Ui.muted("无引用"));
        } else {
            for (String ref : commit.getRefs()) {
                refsPanel.add(new Badge(ref, refColor(ref)));
            }
        }
        refsPanel.revalidate();
        refsPanel.repaint();

        fileModel.setRowCount(0);
        filesCountLabel.setText("加载中…");
        diffButton.setEnabled(false);
        resetButton.setEnabled(true);
        revertButton.setEnabled(true);
        detailCards.show(detailHost, "detail");

        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("加载提交详情", this, () -> service.filesOfCommit(commit.getHash()), files -> {
            if (token != detailsToken || selectedCommit != commit) {
                return;
            }
            changedFiles = files;
            fileModel.setRowCount(0);
            for (ChangedFile file : files) {
                fileModel.addRow(new Object[]{
                        file.getType(),
                        file.getPath(),
                        String.valueOf(file.getAdditions()),
                        String.valueOf(file.getDeletions())});
            }
            filesCountLabel.setText(files.size() + " 个文件 · 双击查看差异");
            updateFileActions();
        }, error -> {
            if (token != detailsToken) {
                return;
            }
            filesCountLabel.setText("加载失败");
            AppContext.toast(error.getMessage(), false);
        });
    }

    private void clearDetails() {
        selectedCommit = null;
        changedFiles = new ArrayList<>();
        detailsToken++;
        fileModel.setRowCount(0);
        filesCountLabel.setText("");
        diffButton.setEnabled(false);
        resetButton.setEnabled(false);
        revertButton.setEnabled(false);
        detailCards.show(detailHost, "empty");
    }

    private void updateFileActions() {
        diffButton.setEnabled(selectedCommit != null && filesTable.getSelectedRow() >= 0
                && filesTable.getSelectedRow() < changedFiles.size());
    }

    private void showSelectedFileDiff() {
        final CommitInfo commit = selectedCommit;
        int row = filesTable.getSelectedRow();
        if (commit == null) {
            return;
        }
        if (row < 0 || row >= changedFiles.size()) {
            AppContext.toast("请先在变更文件列表中选择一个文件", false);
            return;
        }
        final ChangedFile file = changedFiles.get(row);
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("加载文件差异", this, () -> service.diffOfCommitFile(commit.getHash(), file.getPath()),
                diff -> DiffDialog.showDiff(this, file.getPath(), diff));
    }

    private void resetSelected() {
        final CommitInfo commit = selectedCommit;
        if (commit == null) {
            return;
        }
        Object[] options = {"Soft · 仅移动 HEAD", "Mixed · 重置暂存区", "Hard · 丢弃全部修改", "取消"};
        String message = "<html><body style='width:340px;font-family:sans-serif'>"
                + "将当前分支回退到提交 <b>" + Ui.escape(commit.getShortHash()) + "</b>："
                + Ui.escape(Ui.truncate(commit.getSubject(), 40))
                + "<br><br>Soft：仅移动 HEAD，工作区与暂存区不变<br>"
                + "Mixed：重置暂存区，保留工作区修改<br>"
                + "Hard：丢弃工作区与暂存区的全部修改</body></html>";
        JLabel label = new JLabel(message);
        label.setFont(Theme.font(13));
        label.setForeground(Theme.TEXT);
        int choice = JOptionPane.showOptionDialog(this, label, "回退版本",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[3]);
        if (choice < 0 || choice > 2) {
            return;
        }
        final String mode = choice == 0 ? "soft" : choice == 1 ? "mixed" : "hard";
        if ("hard".equals(mode) && !Ui.confirm(this, "确认 Hard 回退",
                "Hard 模式会永久丢弃工作区与暂存区中所有未提交的修改，是否继续？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("回退版本", this, () -> {
            service.reset(commit.getHash(), mode);
            return mode;
        }, done -> {
            AppContext.toast("已回退到 " + commit.getShortHash() + "（" + done + "）", true);
            reload(true);
            refreshChrome();
        });
    }

    private void revertSelected() {
        final CommitInfo commit = selectedCommit;
        if (commit == null) {
            return;
        }
        if (!Ui.confirm(this, "撤销提交", "将创建一个新的提交，反向应用提交 "
                + commit.getShortHash() + " 的修改。\n是否继续？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("撤销提交", this, () -> service.revert(commit.getHash()), created -> {
            AppContext.toast("已生成撤销提交：" + shortHash(created), true);
            reload(true);
            refreshChrome();
        });
    }

    private void copyHash() {
        if (selectedCommit == null) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(selectedCommit.getHash()), null);
        AppContext.toast("已复制提交哈希", true);
    }

    private void refreshChrome() {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.refreshRepoChrome();
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String shortHash(String hash) {
        if (hash == null) {
            return "";
        }
        return hash.length() > 8 ? hash.substring(0, 8) : hash;
    }

    private static Color refColor(String ref) {
        if ("HEAD".equals(ref)) {
            return Theme.SUCCESS;
        }
        if (ref != null && ref.startsWith("tag: ")) {
            return Theme.WARNING;
        }
        if (ref != null && ref.contains("/")) {
            return Theme.INFO;
        }
        return Theme.ACCENT;
    }

    private static final class FileStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setFont(Theme.font(11));
            String text = value == null ? "" : value.toString();
            Color color;
            if (column == 0) {
                color = ChangedFile.ADD.equals(text) ? Theme.SUCCESS
                        : ChangedFile.DELETE.equals(text) ? Theme.DANGER
                        : ChangedFile.RENAME.equals(text) || ChangedFile.COPY.equals(text)
                        ? Theme.INFO : Theme.WARNING;
            } else if (column == 2) {
                color = Theme.SUCCESS;
            } else if (column == 3) {
                color = Theme.DANGER;
            } else {
                color = Theme.TEXT;
                setToolTipText(text);
            }
            setForeground(selected ? Color.WHITE : color);
            return this;
        }
    }

    private static final class HistoryData {
        final GitService service;
        final List<CommitInfo> commits;
        final List<BranchInfo> branches;
        final String startRef;

        HistoryData(GitService service, List<CommitInfo> commits, List<BranchInfo> branches, String startRef) {
            this.service = service;
            this.commits = commits;
            this.branches = branches;
            this.startRef = startRef;
        }
    }
}
