package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.UiProgressMonitor;
import com.gitui.ui.components.VectorIcons;

import org.eclipse.jgit.api.MergeResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 远程同步：origin 配置、fetch / pull / push 与本次会话同步记录。
 */
public class RemotePanel extends JPanel implements ScreenPanel {

    private final JLabel summaryLabel = Ui.sub("");
    private final JLabel branchValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);
    private final JLabel aheadValue = Ui.label("—", 13, Font.BOLD, Theme.INFO);
    private final JLabel behindValue = Ui.label("—", 13, Font.BOLD, Theme.WARNING);
    private final JLabel authValue = Ui.label("—", 13, Font.BOLD, Theme.TEXT);

    private final JTextField urlField = Ui.textField("https://github.com/user/repo.git");
    private final JTextArea logArea = new JTextArea();

    private boolean loading;

    public RemotePanel() {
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
        texts.add(Ui.title("远程同步", 22));
        texts.add(Box.createVerticalStrut(4));
        summaryLabel.setForeground(Theme.SUBTEXT);
        texts.add(summaryLabel);
        header.add(texts, BorderLayout.WEST);

        PillButton refresh = new PillButton("刷新状态", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        refresh.addActionListener(e -> refresh());
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.add(refresh);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints top = new GridBagConstraints();
        top.gridx = 0;
        top.gridy = 0;
        top.gridwidth = 2;
        top.weightx = 1;
        top.fill = GridBagConstraints.HORIZONTAL;
        top.insets = new Insets(0, 0, 14, 0);
        body.add(buildRemoteCard(), top);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 1;
        left.weightx = 0.44;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 14);
        body.add(buildActionsCard(), left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 1;
        right.weightx = 0.56;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        body.add(buildLogCard(), right);
        return body;
    }

    private JPanel buildRemoteCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));
        card.add(Ui.cardHeader("远程仓库", "配置 origin 地址并查看分支跟踪状态"), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        JPanel urlRow = new JPanel(new BorderLayout(8, 0));
        urlRow.setOpaque(false);
        urlRow.add(urlField, BorderLayout.CENTER);
        PillButton save = new PillButton("保存地址", VectorIcons.Kind.LINK, PillButton.Style.SOFT);
        save.addActionListener(e -> saveUrl());
        PillButton visit = new PillButton("访问", VectorIcons.Kind.LINK, PillButton.Style.GHOST);
        visit.addActionListener(e -> openRemoteInBrowser());
        JPanel urlButtons = new JPanel();
        urlButtons.setOpaque(false);
        urlButtons.setLayout(new BoxLayout(urlButtons, BoxLayout.X_AXIS));
        PillButton credentials = new PillButton("凭据", VectorIcons.Kind.KEY, PillButton.Style.GHOST);
        credentials.setToolTipText("登录后仍可在这里补充访问令牌或 SSH 私钥，保存后立即用于推送");
        credentials.addActionListener(e -> CredentialDialog.show(this, () -> {
            onShow();
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.refreshRepoChrome();
            }
        }));
        urlButtons.add(credentials);
        urlButtons.add(Box.createHorizontalStrut(8));
        urlButtons.add(save);
        urlButtons.add(Box.createHorizontalStrut(8));
        urlButtons.add(visit);
        urlRow.add(urlButtons, BorderLayout.EAST);
        content.add(urlRow, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(1, 4, 16, 0));
        info.setOpaque(false);
        info.add(infoCell(VectorIcons.Kind.BRANCH, "当前分支", branchValue));
        info.add(infoCell(VectorIcons.Kind.UPLOAD, "待推送", aheadValue));
        info.add(infoCell(VectorIcons.Kind.DOWNLOAD, "待拉取", behindValue));
        info.add(infoCell(VectorIcons.Kind.KEY, "认证方式", authValue));
        content.add(info, BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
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
        labelRow.add(Ui.muted(title));
        labelRow.add(Box.createHorizontalGlue());
        labelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        cell.add(labelRow);
        cell.add(Box.createVerticalStrut(5));
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        cell.add(value);
        return cell;
    }

    private JPanel buildActionsCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.add(Ui.cardHeader("同步操作", "网络操作在后台线程执行，进度显示在状态栏"), BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        list.add(actionRow(new PillButton("获取更新", VectorIcons.Kind.DOWNLOAD, PillButton.Style.SOFT),
                "下载远端提交与分支信息，不修改工作区", e -> fetch()));
        list.add(Box.createVerticalStrut(12));
        list.add(actionRow(new PillButton("拉取并合并", VectorIcons.Kind.SYNC, PillButton.Style.SOFT),
                "fetch 后将远端提交合并到当前分支", e -> pull()));
        list.add(Box.createVerticalStrut(12));
        list.add(actionRow(new PillButton("推送", VectorIcons.Kind.UPLOAD, PillButton.Style.PRIMARY),
                "将当前分支上传到 origin", e -> push(false)));
        list.add(Box.createVerticalStrut(12));
        list.add(actionRow(new PillButton("强制推送", VectorIcons.Kind.WARNING, PillButton.Style.DANGER),
                "覆盖远端分支历史，仅用于个人仓库", e -> push(true)));
        list.add(Box.createVerticalGlue());
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel actionRow(PillButton button, String description,
                             java.awt.event.ActionListener listener) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        button.setPreferredSize(new Dimension(142, 36));
        button.setMinimumSize(new Dimension(142, 36));
        button.addActionListener(listener);
        row.add(button, BorderLayout.WEST);
        JLabel desc = Ui.label("<html><div style='width:210px'>" + Ui.escape(description) + "</div></html>",
                11, Font.PLAIN, Theme.MUTED);
        row.add(desc, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return row;
    }

    private JPanel buildLogCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 14, 20));

        PillButton clear = new PillButton("清空", VectorIcons.Kind.TRASH, PillButton.Style.GHOST);
        clear.addActionListener(e -> logArea.setText("尚无同步记录。\n获取更新、拉取或推送后，结果会显示在这里。\n"));
        card.add(Ui.cardHeader("同步记录", "本次运行的 fetch / pull / push 结果", clear),
                BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setFont(Theme.font(12));
        logArea.setForeground(Theme.TEXT);
        Color logSurface = Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2;
        logArea.setBackground(logSurface);
        logArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setText("尚无同步记录。\n获取更新、拉取或推送后，结果会显示在这里。\n");

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 26)));
        scroll.getViewport().setBackground(logSurface);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private void refresh() {
        if (loading || !AppContext.hasRepo()) {
            return;
        }
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        loading = true;
        TaskRunner.run("读取远程状态", this, () -> {
            String url = service.remoteUrl();
            String branch = service.currentBranchDisplay();
            int[] aheadBehind = service.aheadBehind();
            return new RemoteState(service, url, branch, aheadBehind);
        }, state -> {
            loading = false;
            if (state.service != AppContext.git()) {
                return;
            }
            urlField.setText(state.url);
            branchValue.setText(state.branch);
            if (state.ahead < 0 || state.behind < 0) {
                aheadValue.setText("—");
                behindValue.setText("—");
                summaryLabel.setText("当前分支 " + state.branch
                        + (state.url.isEmpty() ? " · 尚未配置远程地址" : " · 尚未建立跟踪关系"));
            } else {
                aheadValue.setText(state.ahead + " 个提交");
                behindValue.setText(state.behind + " 个提交");
                summaryLabel.setText("当前分支 " + state.branch + " · 待推送 " + state.ahead
                        + " · 待拉取 " + state.behind);
            }
            Account account = AppContext.account();
            if (account == null || account.isGuest()) {
                authValue.setText("本地访客 · 未配置凭据");
                authValue.setForeground(Theme.WARNING);
            } else if (account.isSsh()) {
                authValue.setText("SSH 私钥 · " + account.getUsername());
                authValue.setForeground(Theme.SUCCESS);
            } else {
                authValue.setText("访问令牌 · " + account.getUsername());
                authValue.setForeground(Theme.SUCCESS);
            }
        }, error -> {
            loading = false;
            AppContext.toast(error.getMessage(), false);
        });
    }

    /** 远程域名与当前登录平台不一致时，当场提示而不是等推送失败。 */
    private void warnIfPlatformMismatch(String url, boolean notify) {
        String warning = com.gitui.core.RemoteGuard.mismatch(url, AppContext.account());
        if (warning == null) {
            return;
        }
        appendLog("远程提醒", warning, false);
        if (notify) {
            AppContext.toast("远程地址与登录平台不一致，推送会失败", false);
        }
    }

    private void saveUrl() {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        final String url = urlField.getText().trim();
        if (url.isEmpty()) {
            AppContext.toast("远程仓库地址不能为空", false);
            return;
        }
        TaskRunner.run("配置远程仓库", this, () -> {
            service.setRemoteUrl(url);
            return url;
        }, saved -> {
            AppContext.toast("远程地址已保存", true);
            appendLog("配置远程", saved, true);
            warnIfPlatformMismatch(saved, true);
            refresh();
        });
    }

    private void openRemoteInBrowser() {
        String url = urlField.getText().trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            AppContext.toast("当前地址不是 HTTP(S) 链接，无法在浏览器中打开", false);
            return;
        }
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            AppContext.toast("无法打开浏览器：" + e.getMessage(), false);
        }
    }

    private void fetch() {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("获取远程更新", this, () -> {
            service.fetch(new UiProgressMonitor());
            return null;
        }, ignored -> {
            AppContext.toast("已获取远程更新", true);
            appendLog("fetch", "origin 更新完成", true);
            refresh();
        }, error -> syncFailed("fetch", error));
    }

    private void pull() {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        TaskRunner.run("拉取并合并", this, () -> service.pull(new UiProgressMonitor()),
                result -> {
                    if (result != null && !result.getMergeStatus().isSuccessful()) {
                        appendLog("pull", "合并状态：" + result.getMergeStatus(), false);
                        Ui.error(this, "拉取未完成", "合并状态：" + result.getMergeStatus()
                                + "\n若存在冲突，请到「工作区」解决后提交。");
                        return;
                    }
                    AppContext.toast("拉取完成："
                            + (result == null ? "" : result.getMergeStatus()), true);
                    appendLog("pull", "合并状态："
                            + (result == null ? "已是最新" : result.getMergeStatus()), true);
                    refresh();
                }, error -> syncFailed("pull", error));
    }

    private void push(boolean force) {
        final GitService service = AppContext.git();
        if (service == null) {
            return;
        }
        if (force && !Ui.confirm(this, "强制推送",
                "强制推送会用本地分支覆盖远端同名分支，\n可能丢失其他人的提交，确定继续吗？")) {
            return;
        }
        TaskRunner.run(force ? "强制推送" : "推送", this,
                () -> service.push(force, new UiProgressMonitor()),
                message -> {
                    AppContext.toast(message, true);
                    appendLog(force ? "push --force" : "push", message, true);
                    refresh();
                }, error -> syncFailed(force ? "push --force" : "push", error));
    }

    private void syncFailed(String action, Exception error) {
        String message = error.getMessage() == null ? error.toString() : error.getMessage();
        appendLog(action, message, false);
        Ui.error(this, "同步失败", message);
    }

    private void appendLog(String action, String detail, boolean success) {
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String safeDetail = com.gitui.core.OperationLogger.redactSensitive(detail);
        String line = "[" + time + "] " + (success ? "[OK] " : "[FAIL] ") + action
                + " · " + safeDetail.replace('\n', ' ').replace('\r', ' ') + "\n";
        if (logArea.getText().startsWith("尚无同步记录")) {
            logArea.setText("");
        }
        logArea.append(line);
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private static final class RemoteState {
        final GitService service;
        final String url;
        final String branch;
        final int ahead;
        final int behind;

        RemoteState(GitService service, String url, String branch, int[] aheadBehind) {
            this.service = service;
            this.url = url == null ? "" : url;
            this.branch = branch;
            this.ahead = aheadBehind == null ? -1 : aheadBehind[0];
            this.behind = aheadBehind == null ? -1 : aheadBehind[1];
        }
    }
}
