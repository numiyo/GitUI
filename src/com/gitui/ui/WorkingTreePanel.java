package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.FileStatusInfo;
import com.gitui.core.GitService;
import com.gitui.core.SmartAssistant;
import com.gitui.data.Db;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作区：文件状态、暂存区操作、提交与本地智能说明。
 */
public class WorkingTreePanel extends JPanel implements ScreenPanel {

    private final JLabel summaryLabel = Ui.sub("");
    private final CardLayout statusCards = new CardLayout();
    private final JPanel statusHost = new JPanel(statusCards);

    private final DefaultTableModel statusModel = new DefaultTableModel(
            new String[]{"文件", "状态", "暂存区"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable statusTable = new JTable(statusModel);
    private final JTextArea messageArea = Ui.textArea("描述本次更改的提交说明");
    private final JCheckBox amend = new JCheckBox("修正上一次提交（amend）");
    private final JCheckBox readmeTidy = new JCheckBox("提交后整理 README 排版");
    private final JLabel stagedLabel = Ui.label("已暂存 0 个文件", 11, Font.BOLD, Theme.ACCENT);
    private final JLabel branchHint = Ui.muted("");
    private final JPanel mergeNotice = new JPanel(new BorderLayout(12, 0));
    private final PillButton abortMergeButton = new PillButton("中止合并", VectorIcons.Kind.UNDO,
            PillButton.Style.DANGER);

    private final PillButton stageSelected = new PillButton("暂存所选", VectorIcons.Kind.PLUS,
            PillButton.Style.SOFT);
    private final PillButton unstageSelected = new PillButton("取消暂存", VectorIcons.Kind.UNDO,
            PillButton.Style.GHOST);
    private final PillButton discardSelected = new PillButton("放弃更改", VectorIcons.Kind.TRASH,
            PillButton.Style.DANGER);
    private final PillButton stageAll = new PillButton("全部暂存", VectorIcons.Kind.CHECK,
            PillButton.Style.SOFT);
    private final PillButton commitButton = new PillButton("提交更改", VectorIcons.Kind.CHECK,
            PillButton.Style.PRIMARY);
    private final PillButton smartButton = new PillButton("智能生成说明", VectorIcons.Kind.SPARK,
            PillButton.Style.SOFT);

    private List<FileStatusInfo> statuses = new ArrayList<FileStatusInfo>();
    private String branch = "";
    private boolean loading;
    private static String pendingMessage;

    public WorkingTreePanel() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        messageArea.getInputMap().put(javax.swing.KeyStroke.getKeyStroke(
                java.awt.event.KeyEvent.VK_ENTER, java.awt.event.InputEvent.CTRL_DOWN_MASK), "commit-worktree");
        messageArea.getActionMap().put("commit-worktree", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                commit();
            }
        });
        messageArea.setToolTipText("Ctrl+Enter 提交；提交说明留空时先生成建议");
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("工作区", 22));
        texts.add(Box.createVerticalStrut(4));
        summaryLabel.setForeground(Theme.SUBTEXT);
        texts.add(summaryLabel);
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton refresh = new PillButton("刷新", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> refresh(false));
        actions.add(refresh);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0;
        lc.gridy = 0;
        lc.weightx = 0.62;
        lc.weighty = 1;
        lc.fill = GridBagConstraints.BOTH;
        lc.insets = new Insets(0, 0, 0, 14);
        body.add(buildStatusCard(), lc);

        GridBagConstraints rc = new GridBagConstraints();
        rc.gridx = 1;
        rc.gridy = 0;
        rc.weightx = 0.38;
        rc.weighty = 1;
        rc.fill = GridBagConstraints.BOTH;
        body.add(buildComposerCard(), rc);
        return body;
    }

    private JPanel buildStatusCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));

        stageAll.addActionListener(e -> stageAll());
        JPanel cardHeader = new JPanel();
        cardHeader.setOpaque(false);
        cardHeader.setLayout(new BoxLayout(cardHeader, BoxLayout.Y_AXIS));
        cardHeader.add(Ui.cardHeader("文件变更", "双击文件查看差异", stageAll));
        mergeNotice.setOpaque(true);
        mergeNotice.setBackground(new Color(0x43, 0x32, 0x24));
        mergeNotice.setBorder(new EmptyBorder(8, 10, 8, 10));
        mergeNotice.add(Ui.label("正在合并：解决冲突文件后暂存并提交，或中止本次合并。",
                12, Font.BOLD, Theme.WARNING), BorderLayout.CENTER);
        abortMergeButton.addActionListener(e -> abortMerge());
        mergeNotice.add(abortMergeButton, BorderLayout.EAST);
        mergeNotice.setVisible(false);
        cardHeader.add(Box.createVerticalStrut(8));
        cardHeader.add(mergeNotice);
        card.add(cardHeader, BorderLayout.NORTH);

        Ui.styleTable(statusTable);
        statusTable.setRowHeight(36);
        statusTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        statusTable.getColumnModel().getColumn(0).setPreferredWidth(420);
        statusTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        statusTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        statusTable.getColumnModel().getColumn(1).setCellRenderer(new StatusRenderer());
        statusTable.getColumnModel().getColumn(2).setCellRenderer(new StatusRenderer());
        statusTable.getSelectionModel().addListSelectionListener(e -> updateActions());
        statusTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && statusTable.getSelectedRow() >= 0) {
                    showDiff();
                }
            }
        });

        JScrollPane scroll = Ui.scroll(statusTable);
        statusHost.setOpaque(false);
        statusHost.add(scroll, "list");
        PillButton refreshButton = new PillButton("刷新状态", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refreshButton.addActionListener(e -> refresh(false));
        statusHost.add(Ui.emptyState(VectorIcons.Kind.CHECK, "工作区干净",
                "没有未提交的更改，可以切换到「README 编辑器」写点文档。", refreshButton), "clean");
        card.add(statusHost, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        stageSelected.addActionListener(e -> stageSelected());
        unstageSelected.addActionListener(e -> unstageSelected());
        discardSelected.addActionListener(e -> discardSelected());
        actions.add(stageSelected);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(unstageSelected);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(discardSelected);
        actions.add(Box.createHorizontalGlue());
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildComposerCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(Ui.title("提交更改", 16), BorderLayout.NORTH);
        branchHint.setFont(Theme.font(11));
        head.add(branchHint, BorderLayout.SOUTH);
        card.add(head, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel messageLabel = Ui.muted("提交说明");
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(messageLabel);
        content.add(Box.createVerticalStrut(6));

        messageArea.setFont(Theme.font(13));
        messageArea.setRows(6);
        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 34)));
        messageScroll.getViewport().setBackground(Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2);
        messageScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageScroll.setPreferredSize(new Dimension(0, 140));
        messageScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        content.add(messageScroll);
        content.add(Box.createVerticalStrut(8));

        JPanel smartRow = new JPanel();
        smartRow.setOpaque(false);
        smartRow.setLayout(new BoxLayout(smartRow, BoxLayout.X_AXIS));
        smartRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        smartButton.setToolTipText("本地分析变更文件，按约定式提交规范生成说明（不联网）");
        smartButton.addActionListener(e -> suggestMessage());
        smartRow.add(smartButton);
        smartRow.add(Box.createHorizontalGlue());
        smartRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        content.add(smartRow);
        content.add(Box.createVerticalStrut(6));

        readmeTidy.setOpaque(false);
        readmeTidy.setFont(Theme.font(11));
        readmeTidy.setForeground(Theme.MUTED);
        readmeTidy.setToolTipText("开启后每次提交成功都会整理仓库 README.md 的标题层级与空行（本地规则，不改写文字）");
        readmeTidy.addActionListener(e -> toggleReadmeTidy());
        readmeTidy.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(readmeTidy);
        content.add(Box.createVerticalStrut(6));

        amend.setOpaque(false);
        amend.setForeground(Theme.SUBTEXT);
        amend.setFont(Theme.font(12));
        amend.setAlignmentX(Component.LEFT_ALIGNMENT);
        amend.addActionListener(e -> updateActions());
        content.add(amend);
        content.add(Box.createVerticalStrut(8));

        stagedLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(stagedLabel);
        content.add(Box.createVerticalGlue());

        JLabel hint = Ui.label("<html><div style='width:300px'>提交前请先暂存要包含的文件；"
                + "提交会记录当前账号作为作者。若没有暂存内容，将提示是否暂存全部更改。</div></html>",
                10, Font.PLAIN, Theme.MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(hint);
        content.add(Box.createVerticalStrut(10));

        commitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        commitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        commitButton.addActionListener(e -> commit());
        content.add(commitButton);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        readmeTidy.setSelected(!"false".equals(Db.getSetting("readme.tidy", "true")));
        if (pendingMessage != null) {
            messageArea.setText(pendingMessage);
            messageArea.setCaretPosition(0);
            pendingMessage = null;
        }
        refresh(false);
    }

    /** 由 README 编辑器把生成的提交说明递交给本面板。 */
    public static void offerMessage(String message) {
        pendingMessage = message;
    }

    private void refresh(boolean silent) {
        if (loading) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        loading = true;
        TaskRunner.run("读取工作区", this, () -> {
            List<FileStatusInfo> list = service.status();
            return new WorkData(service, list, service.currentBranchDisplay(), service.mergeInProgress());
        }, data -> {
            loading = false;
            if (data.service != AppContext.git()) {
                return;
            }
            statuses = data.statuses;
            branch = data.branch;
            mergeNotice.setVisible(data.mergeInProgress);
            statusModel.setRowCount(0);
            for (FileStatusInfo info : statuses) {
                statusModel.addRow(new Object[]{info.getPath(), info.getLabel(), info.stageLabel()});
            }
            long staged = 0;
            for (FileStatusInfo info : statuses) {
                if (info.isStaged()) {
                    staged++;
                }
            }
            int unstaged = statuses.size() - (int) staged;
            summaryLabel.setText("分支 " + branch + " · " + statuses.size() + " 个文件待处理");
            stagedLabel.setText("已暂存 " + staged + " 个文件 · 未暂存 " + unstaged + " 个文件");
            branchHint.setText("提交到当前分支：" + branch);
            statusCards.show(statusHost, statuses.isEmpty() ? "clean" : "list");
            updateActions();
            refreshChrome();
        }, error -> {
            loading = false;
            if (!silent) {
                Ui.error(this, "读取工作区失败", error.getMessage());
            }
        });
    }

    private void refreshChrome() {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.refreshRepoChrome();
        }
    }

    private void updateActions() {
        int[] rows = statusTable.getSelectedRows();
        boolean any = rows.length > 0;
        boolean staged = false;
        for (int row : rows) {
            int modelRow = statusTable.convertRowIndexToModel(row);
            if (modelRow >= 0 && modelRow < statuses.size() && statuses.get(modelRow).isStaged()) {
                staged = true;
                break;
            }
        }
        stageSelected.setEnabled(any);
        unstageSelected.setEnabled(staged);
        discardSelected.setEnabled(any);
        stageAll.setEnabled(!statuses.isEmpty());
        smartButton.setEnabled(!statuses.isEmpty());
        commitButton.setEnabled(!statuses.isEmpty() || amend.isSelected());
    }

    private List<FileStatusInfo> selectedInfos() {
        List<FileStatusInfo> selected = new ArrayList<FileStatusInfo>();
        for (int row : statusTable.getSelectedRows()) {
            int modelRow = statusTable.convertRowIndexToModel(row);
            if (modelRow >= 0 && modelRow < statuses.size()) {
                selected.add(statuses.get(modelRow));
            }
        }
        return selected;
    }

    private void stageSelected() {
        List<FileStatusInfo> selected = selectedInfos();
        if (selected.isEmpty()) {
            AppContext.toast("请先选择文件", false);
            return;
        }
        List<String> paths = new ArrayList<String>();
        for (FileStatusInfo info : selected) {
            paths.add(info.getPath());
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("暂存文件", this, () -> {
            service.stage(paths);
            return paths.size();
        }, count -> {
            AppContext.toast("已暂存 " + count + " 个文件", true);
            refresh(true);
        });
    }

    private void unstageSelected() {
        List<FileStatusInfo> selected = selectedInfos();
        if (selected.isEmpty()) {
            AppContext.toast("请先选择文件", false);
            return;
        }
        List<String> paths = new ArrayList<String>();
        for (FileStatusInfo info : selected) {
            paths.add(info.getPath());
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("取消暂存", this, () -> {
            service.unstage(paths);
            return paths.size();
        }, count -> {
            AppContext.toast("已取消暂存 " + count + " 个文件", true);
            refresh(true);
        });
    }

    private void discardSelected() {
        List<FileStatusInfo> selected = selectedInfos();
        if (selected.isEmpty()) {
            AppContext.toast("请先选择文件", false);
            return;
        }
        List<String> paths = new ArrayList<String>();
        boolean skipped = false;
        for (FileStatusInfo info : selected) {
            if ("?".equals(info.getCode())) {
                skipped = true;
                continue;
            }
            paths.add(info.getPath());
        }
        if (paths.isEmpty()) {
            AppContext.toast("未跟踪文件需要手动删除，无法通过 Git 放弃更改", false);
            return;
        }
        if (!Ui.confirm(this, "放弃更改", "将丢弃以下文件的所有未提交修改，操作无法撤销：\n"
                + join(paths))) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        final boolean skippedUntracked = skipped;
        TaskRunner.run("放弃更改", this, () -> {
            service.discardChanges(paths);
            return paths.size();
        }, count -> {
            AppContext.toast("已放弃 " + count + " 个文件的修改"
                    + (skippedUntracked ? "（未跟踪文件已跳过）" : ""), true);
            refresh(true);
        });
    }

    private void stageAll() {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("全部暂存", this, () -> {
            service.stageAll();
            return null;
        }, ignored -> {
            AppContext.toast("已暂存全部更改", true);
            refresh(true);
        });
    }

    private void showDiff() {
        int row = statusTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        int modelRow = statusTable.convertRowIndexToModel(row);
        if (modelRow < 0 || modelRow >= statuses.size()) {
            return;
        }
        final FileStatusInfo info = statuses.get(modelRow);
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("读取差异", this,
                () -> service.diffWorkingTree(info.getPath(), info.isStaged()),
                diff -> DiffDialog.showDiff(this, info.getPath() + "  ·  " + info.stageLabel(), diff));
    }

    private void commit() {
        String message = messageArea.getText().trim();
        if (message.isEmpty()) {
            generateThenCommit();
            return;
        }
        doCommit(message);
    }

    /** 说明为空时先用本地规则生成，再继续提交。 */
    private void generateThenCommit() {
        final GitService git = AppContext.git();
        if (git == null) {
            return;
        }
        messageArea.setText("正在本地生成说明…");
        TaskRunner.run("分析工作区变更", this, () -> SmartAssistant.suggestMessage(git),
                text -> {
                    if (text == null || text.trim().isEmpty()) {
                        messageArea.setText("");
                        AppContext.toast("没有可提交的更改", false);
                        return;
                    }
                    messageArea.setText(text);
                    messageArea.setCaretPosition(0);
                    doCommit(text);
                },
                error -> {
                    messageArea.setText("");
                    Ui.error(this, "生成失败", error.getMessage());
                });
    }

    private void doCommit(final String message) {
        final boolean amendValue = amend.isSelected();
        boolean hasStaged = false;
        for (FileStatusInfo info : statuses) {
            if (info.isStaged()) {
                hasStaged = true;
                break;
            }
        }
        if (!hasStaged && statuses.isEmpty() && !amendValue) {
            AppContext.toast("没有可提交的更改", false);
            return;
        }
        if (!hasStaged && !amendValue
                && !Ui.confirm(this, "提交更改", "当前没有已暂存的文件，是否暂存全部更改后提交？")) {
            return;
        }
        final boolean stageFirst = !hasStaged && !amendValue;
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("提交更改", this, () -> {
            if (stageFirst) {
                service.stageAll();
            }
            return service.commit(message, amendValue);
        }, hash -> {
            AppContext.toast("提交成功：" + (hash.length() > 7 ? hash.substring(0, 7) : hash), true);
            messageArea.setText("");
            amend.setSelected(false);
            refresh(true);
            maybeTidyReadme();
        });
    }

    private void abortMerge() {
        if (!Ui.confirm(this, "中止合并", "将恢复合并开始前的版本，并丢弃本次合并产生的冲突解决内容。确定继续吗？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) return;
        TaskRunner.run("中止合并", this, () -> {
            service.abortMerge();
            return null;
        }, ignored -> {
            AppContext.toast("已中止合并", true);
            refresh(true);
        });
    }

    /** 手动触发的本地智能说明，只填充输入框。 */
    private void suggestMessage() {
        final GitService git = AppContext.git();
        if (git == null) {
            return;
        }
        smartButton.setEnabled(false);
        TaskRunner.run("分析工作区变更", this, () -> SmartAssistant.suggestMessage(git),
                text -> {
                    smartButton.setEnabled(true);
                    if (text == null || text.trim().isEmpty()) {
                        AppContext.toast("工作区没有变更", false);
                        return;
                    }
                    messageArea.setText(text);
                    messageArea.setCaretPosition(0);
                    AppContext.toast("已根据变更生成说明，可继续编辑", true);
                },
                error -> {
                    smartButton.setEnabled(true);
                    Ui.error(this, "生成失败", error.getMessage());
                });
    }

    private void toggleReadmeTidy() {
        Db.putSetting("readme.tidy", String.valueOf(readmeTidy.isSelected()));
        AppContext.toast(readmeTidy.isSelected()
                ? "已开启：每次提交后自动整理 README 排版"
                : "已关闭：提交后不再改写 README", true);
    }

    /** 提交后按本地规则整理 README 排版，不联网。 */
    private void maybeTidyReadme() {
        if (!readmeTidy.isSelected()) {
            return;
        }
        final File repoDir = AppContext.repoDir();
        if (repoDir == null) {
            return;
        }
        TaskRunner.run("整理 README", this, () -> {
            File readme = new File(repoDir, "README.md");
            if (!readme.isFile()) {
                return Boolean.FALSE;
            }
            String text = new String(java.nio.file.Files.readAllBytes(readme.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
            String tidy = SmartAssistant.tidy(text);
            if (tidy.isEmpty() || tidy.equals(text)) {
                return Boolean.FALSE;
            }
            java.nio.file.Files.write(readme.toPath(), tidy.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Boolean.TRUE;
        }, changed -> {
            if (Boolean.TRUE.equals(changed)) {
                AppContext.toast("README.md 已整理，可在工作区提交", true);
                refresh(true);
            }
        }, error -> AppContext.toast("README 整理失败：" + error.getMessage(), false));
    }

    private static String join(List<String> values) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(value);
        }
        return out.toString();
    }

    private static final class WorkData {
        final GitService service;
        final List<FileStatusInfo> statuses;
        final String branch;
        final boolean mergeInProgress;

        WorkData(GitService service, List<FileStatusInfo> statuses, String branch, boolean mergeInProgress) {
            this.service = service;
            this.statuses = statuses;
            this.branch = branch;
            this.mergeInProgress = mergeInProgress;
        }
    }

    private static final class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setFont(Theme.font(12));
            String text = value == null ? "" : value.toString();
            Color color = Theme.TEXT;
            if (!selected) {
                if (FileStatusInfo.CONFLICT.equals(text)) {
                    color = Theme.DANGER;
                } else if (FileStatusInfo.ADDED.equals(text) || "已暂存".equals(text)) {
                    color = Theme.SUCCESS;
                } else if (FileStatusInfo.MODIFIED.equals(text)) {
                    color = Theme.WARNING;
                } else if (FileStatusInfo.DELETED.equals(text)) {
                    color = new Color(0xFF, 0x9A, 0xA8);
                } else if (FileStatusInfo.UNTRACKED.equals(text)) {
                    color = Theme.INFO;
                } else if ("未暂存".equals(text)) {
                    color = Theme.MUTED;
                }
            }
            setForeground(selected ? Color.WHITE : color);
            return this;
        }
    }
}
