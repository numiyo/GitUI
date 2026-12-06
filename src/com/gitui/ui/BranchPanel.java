package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.BranchInfo;
import com.gitui.core.GitService;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 分支管理：本地/远程分支与标签的创建、切换、合并与删除。
 */
public class BranchPanel extends JPanel implements ScreenPanel {

    private final JLabel summaryLabel = Ui.sub("");

    private final DefaultTableModel localModel = new DefaultTableModel(
            new String[]{"本地分支", "提交", "说明"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel remoteModel = new DefaultTableModel(
            new String[]{"远程分支", "提交", "说明"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel tagModel = new DefaultTableModel(
            new String[]{"标签"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable localTable = new JTable(localModel);
    private final JTable remoteTable = new JTable(remoteModel);
    private final JTable tagTable = new JTable(tagModel);

    private List<BranchInfo> localBranches = new ArrayList<>();
    private List<BranchInfo> remoteBranches = new ArrayList<>();
    private String currentBranch = "";

    public BranchPanel() {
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
        texts.add(Ui.title("分支管理", 22));
        texts.add(Box.createVerticalStrut(4));
        summaryLabel.setForeground(Theme.SUBTEXT);
        texts.add(summaryLabel);
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton refresh = new PillButton("刷新", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> refresh(false));
        PillButton create = new PillButton("新建分支", VectorIcons.Kind.PLUS, PillButton.Style.PRIMARY);
        create.addActionListener(e -> createBranchDialog());
        actions.add(refresh);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(create);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 0.58;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 14);
        body.add(buildLocalCard(), left);

        JPanel right = new JPanel(new GridLayout(2, 1, 0, 14));
        right.setOpaque(false);
        right.add(buildRemoteCard());
        right.add(buildTagCard());

        GridBagConstraints rc = new GridBagConstraints();
        rc.gridx = 1;
        rc.gridy = 0;
        rc.weightx = 0.42;
        rc.weighty = 1;
        rc.fill = GridBagConstraints.BOTH;
        body.add(right, rc);
        return body;
    }

    private JPanel buildLocalCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("本地分支", "双击分支可直接切换"), BorderLayout.NORTH);

        Ui.styleTable(localTable);
        localTable.setRowHeight(38);
        localTable.getColumnModel().getColumn(0).setPreferredWidth(190);
        localTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        localTable.getColumnModel().getColumn(2).setPreferredWidth(320);
        localTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && localTable.getSelectedRow() >= 0) {
                    switchSelected();
                }
            }
        });
        card.add(Ui.scroll(localTable), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton checkout = new PillButton("切换分支", VectorIcons.Kind.BRANCH, PillButton.Style.SOFT);
        checkout.addActionListener(e -> switchSelected());
        PillButton merge = new PillButton("合并到当前", VectorIcons.Kind.MERGE, PillButton.Style.GHOST);
        merge.addActionListener(e -> mergeSelected());
        PillButton delete = new PillButton("删除", VectorIcons.Kind.TRASH, PillButton.Style.DANGER);
        delete.addActionListener(e -> deleteSelected());
        actions.add(checkout);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(merge);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(delete);
        actions.add(Box.createHorizontalGlue());
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRemoteCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("远程分支", "来自 origin 的跟踪分支"), BorderLayout.NORTH);

        Ui.styleTable(remoteTable);
        remoteTable.setRowHeight(34);
        remoteTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        remoteTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        remoteTable.getColumnModel().getColumn(2).setPreferredWidth(200);
        card.add(Ui.scroll(remoteTable), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton checkout = new PillButton("检出为本地分支", VectorIcons.Kind.DOWNLOAD, PillButton.Style.SOFT);
        checkout.addActionListener(e -> checkoutRemote());
        actions.add(checkout);
        actions.add(Box.createHorizontalGlue());
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTagCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("标签", "用于标记发布版本"), BorderLayout.NORTH);

        Ui.styleTable(tagTable);
        tagTable.setRowHeight(32);
        card.add(Ui.scroll(tagTable), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton create = new PillButton("创建标签", VectorIcons.Kind.TAG, PillButton.Style.SOFT);
        create.addActionListener(e -> createTag());
        PillButton delete = new PillButton("删除", VectorIcons.Kind.TRASH, PillButton.Style.DANGER);
        delete.addActionListener(e -> deleteTag());
        actions.add(create);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(delete);
        actions.add(Box.createHorizontalGlue());
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void onShow() {
        refresh(false);
    }

    private void refresh(boolean silent) {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("刷新分支", this, () -> {
            List<BranchInfo> all = service.branches();
            return new BranchData(service, all, service.tags(), service.currentBranchName());
        }, data -> {
            if (data.service != AppContext.git()) {
                return;
            }
            currentBranch = data.current == null ? "" : data.current;
            localBranches = new ArrayList<>();
            remoteBranches = new ArrayList<>();
            for (BranchInfo branch : data.branches) {
                if (branch.isRemote()) {
                    remoteBranches.add(branch);
                } else {
                    localBranches.add(branch);
                }
            }
            localModel.setRowCount(0);
            for (BranchInfo branch : localBranches) {
                localModel.addRow(new Object[]{
                        (branch.isCurrent() ? "★ " : "   ") + branch.getName(),
                        shortHash(branch.getHash()),
                        branch.getSubject()});
            }
            remoteModel.setRowCount(0);
            for (BranchInfo branch : remoteBranches) {
                remoteModel.addRow(new Object[]{
                        branch.getName(),
                        shortHash(branch.getHash()),
                        branch.getSubject()});
            }
            tagModel.setRowCount(0);
            for (String tag : data.tags) {
                tagModel.addRow(new Object[]{tag});
            }
            summaryLabel.setText("当前分支：" + (currentBranch.isEmpty() ? "游离 HEAD" : currentBranch)
                    + " · " + localBranches.size() + " 个本地分支 · "
                    + remoteBranches.size() + " 个远程分支 · " + data.tags.size() + " 个标签");
            refreshChrome();
        }, error -> {
            if (!silent) {
                AppContext.toast(error.getMessage(), false);
            }
        });
    }

    private String shortHash(String hash) {
        return hash == null ? "" : hash.length() > 7 ? hash.substring(0, 7) : hash;
    }

    private void refreshChrome() {
        MainFrame frame = AppContext.mainFrame();
        if (frame != null) {
            frame.refreshRepoChrome();
        }
    }

    private BranchInfo selectedLocal() {
        int row = localTable.getSelectedRow();
        if (row < 0 || row >= localBranches.size()) {
            AppContext.toast("请先选择一个本地分支", false);
            return null;
        }
        return localBranches.get(row);
    }

    private BranchInfo selectedRemote() {
        int row = remoteTable.getSelectedRow();
        if (row < 0 || row >= remoteBranches.size()) {
            AppContext.toast("请先选择远程分支", false);
            return null;
        }
        return remoteBranches.get(row);
    }

    private void switchSelected() {
        BranchInfo branch = selectedLocal();
        if (branch == null) {
            return;
        }
        if (branch.isCurrent()) {
            AppContext.toastInfo("已经是当前分支：" + branch.getName());
            return;
        }
        if (!Ui.confirm(this, "切换分支", "切换到分支「" + branch.getName() + "」？\n工作区文件将同步更新。")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("切换分支", this, () -> {
            service.checkoutBranch(branch.getName());
            return branch.getName();
        }, name -> {
            AppContext.toast("已切换到分支：" + name, true);
            refresh(true);
        });
    }

    private void mergeSelected() {
        BranchInfo branch = selectedLocal();
        if (branch == null) {
            return;
        }
        if (branch.isCurrent()) {
            AppContext.toast("不能将当前分支合并到自身", false);
            return;
        }
        String current = currentBranch.isEmpty() ? "当前分支" : currentBranch;
        if (!Ui.confirm(this, "合并分支", "将「" + branch.getName() + "」合并到「" + current + "」？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("合并分支", this, () -> service.merge(branch.getName()), result -> {
            AppContext.toast("合并完成：" + result.getMergeStatus(), true);
            refresh(true);
        }, error -> {
            Ui.error(this, "合并未完成", error.getMessage());
            refresh(true);
        });
    }

    private void deleteSelected() {
        BranchInfo branch = selectedLocal();
        if (branch == null) {
            return;
        }
        if (branch.isCurrent()) {
            AppContext.toast("不能删除当前分支，请先切换到其他分支", false);
            return;
        }
        if (!Ui.confirm(this, "删除分支", "确定删除分支「" + branch.getName() + "」吗？\n"
                + "未合并的提交可能无法恢复。")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        final String name = branch.getName();
        TaskRunner.run("删除分支", this, () -> {
            service.deleteBranch(name, false);
            return name;
        }, deleted -> {
            AppContext.toast("已删除分支：" + deleted, true);
            refresh(true);
        }, error -> {
            if (Ui.confirm(this, "强制删除", "删除失败：" + error.getMessage()
                    + "\n\n是否强制删除该分支？")) {
                TaskRunner.run("强制删除分支", this, () -> {
                    service.deleteBranch(name, true);
                    return name;
                }, deleted -> {
                    AppContext.toast("已强制删除分支：" + deleted, true);
                    refresh(true);
                }, forceError -> AppContext.toast(forceError.getMessage(), false));
            }
        });
    }

    private void createBranchDialog() {
        JTextField name = Ui.textField("例如 feature/login");
        String[] points = startPoints();
        JComboBox<String> start = Ui.comboBox(points);
        start.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JCheckBox checkout = new JCheckBox("创建后立即切换", true);
        checkout.setOpaque(false);
        checkout.setForeground(Theme.TEXT);
        checkout.setFont(Theme.font(12));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 150));
        JLabel nameLabel = Ui.muted("分支名称");
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        name.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel startLabel = Ui.muted("起点");
        startLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        start.setAlignmentX(Component.LEFT_ALIGNMENT);
        checkout.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(nameLabel);
        form.add(Box.createVerticalStrut(5));
        form.add(name);
        form.add(Box.createVerticalStrut(12));
        form.add(startLabel);
        form.add(Box.createVerticalStrut(5));
        form.add(start);
        form.add(Box.createVerticalStrut(10));
        form.add(checkout);

        int result = JOptionPane.showConfirmDialog(this, form, "新建分支",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        String branchName = name.getText().trim();
        if (branchName.isEmpty()) {
            AppContext.toast("请输入分支名称", false);
            return;
        }
        String startPoint = String.valueOf(start.getSelectedItem());
        boolean doCheckout = checkout.isSelected();
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("创建分支", this, () -> {
            service.createBranch(branchName, startPoint);
            if (doCheckout) {
                service.checkoutBranch(branchName);
            }
            return branchName;
        }, created -> {
            AppContext.toast("分支已创建：" + created, true);
            refresh(true);
        });
    }

    private String[] startPoints() {
        List<String> points = new ArrayList<>();
        points.add("HEAD");
        for (BranchInfo branch : localBranches) {
            points.add(branch.getName());
        }
        return points.toArray(new String[0]);
    }

    private void checkoutRemote() {
        BranchInfo branch = selectedRemote();
        if (branch == null) {
            return;
        }
        String local = suggestLocalName(branch.getName());
        if (local.isEmpty()) {
            AppContext.toast("无法推导本地分支名称", false);
            return;
        }
        if (!Ui.confirm(this, "检出远程分支", "从「" + branch.getName() + "」创建本地分支「"
                + local + "」并切换？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        final String remoteName = branch.getName();
        TaskRunner.run("检出远程分支", this, () -> {
            service.createBranch(local, remoteName);
            service.checkoutBranch(local);
            return local;
        }, name -> {
            AppContext.toast("已切换到新分支：" + name, true);
            refresh(true);
        });
    }

    private String suggestLocalName(String remoteName) {
        if (remoteName == null) {
            return "";
        }
        int slash = remoteName.indexOf('/');
        return slash >= 0 && slash < remoteName.length() - 1
                ? remoteName.substring(slash + 1) : remoteName;
    }

    private void createTag() {
        JTextField name = Ui.textField("例如 v1.0.0");
        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        form.add(Ui.muted("标签名称（基于当前 HEAD）"), BorderLayout.NORTH);
        form.add(name, BorderLayout.CENTER);
        form.setPreferredSize(new Dimension(340, 62));
        int result = JOptionPane.showConfirmDialog(this, form, "创建标签",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        String tag = name.getText().trim();
        if (tag.isEmpty()) {
            AppContext.toast("请输入标签名称", false);
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("创建标签", this, () -> {
            service.createTag(tag);
            return tag;
        }, created -> {
            AppContext.toast("标签已创建：" + created, true);
            refresh(true);
        });
    }

    private void deleteTag() {
        int row = tagTable.getSelectedRow();
        if (row < 0) {
            AppContext.toast("请先选择标签", false);
            return;
        }
        String tag = String.valueOf(tagModel.getValueAt(row, 0));
        if (!Ui.confirm(this, "删除标签", "确定删除标签「" + tag + "」吗？")) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("删除标签", this, () -> {
            service.deleteTag(tag);
            return tag;
        }, deleted -> {
            AppContext.toast("标签已删除：" + deleted, true);
            refresh(true);
        });
    }

    private static final class BranchData {
        final GitService service;
        final List<BranchInfo> branches;
        final List<String> tags;
        final String current;

        BranchData(GitService service, List<BranchInfo> branches, List<String> tags, String current) {
            this.service = service;
            this.branches = branches;
            this.tags = tags;
            this.current = current;
        }
    }
}
