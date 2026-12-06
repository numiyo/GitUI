package com.gitui.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;

/** 登录与凭据设置里的教程：访问令牌、SSH 公钥。 */
public final class HelpDialog {

    private HelpDialog() {
    }

    public static void show(Component parent, int tab) {
        Window owner = javax.swing.SwingUtilities.getWindowAncestor(parent);
        final JDialog dialog = new JDialog(owner, "凭据教程", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(new Color(0x0C, 0x14, 0x0F));
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 34)),
                new EmptyBorder(20, 22, 16, 22)));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = Ui.title("怎么拿到可用的凭据", 19);
        JLabel subtitle = Ui.muted("GitHub / Gitee 的 git 推送都不接受账号密码，只能用访问令牌或 SSH 私钥");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(4));
        head.add(subtitle);
        root.add(head, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.font(12));
        tabs.addTab("访问令牌（PAT）", page(TOKEN));
        tabs.addTab("SSH 私钥", page(SSH));
        tabs.setSelectedIndex(Math.max(0, Math.min(1, tab)));
        root.add(tabs, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        com.gitui.ui.components.PillButton close =
                new com.gitui.ui.components.PillButton("知道了", com.gitui.ui.components.PillButton.Style.PRIMARY);
        close.addActionListener(e -> dialog.dispose());
        actions.add(close);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setSize(new Dimension(600, 520));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "gitui-close");
        dialog.getRootPane().getActionMap().put("gitui-close", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dialog.dispose();
            }
        });
        dialog.setVisible(true);
    }

    private static JScrollPane page(String html) {
        JEditorPane pane = new JEditorPane("text/html", html);
        pane.setEditable(false);
        pane.setBackground(new Color(0x0A, 0x11, 0x0D));
        pane.setForeground(Theme.TEXT);
        pane.setBorder(new EmptyBorder(12, 14, 12, 14));
        pane.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 30)));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(new Color(0x0A, 0x11, 0x0D));
        return scroll;
    }

    private static String style() {
        return "background:#0A110D;color:#EDF2F3;font-family:'Microsoft YaHei';font-size:12px;"
                + "line-height:1.85;";
    }

    private static final String TOKEN = "<html><body style=\"" + style() + "\">"
            + "<p style='color:#8FB6C6;font-size:13px'>一、Gitee 私人令牌</p>"
            + "<ol>"
            + "<li>浏览器登录 gitee.com，右上角头像 → <b>设置</b></li>"
            + "<li>左侧菜单找到 <b>安全设置 → 私人令牌</b></li>"
            + "<li>点 <b>生成新令牌</b>，描述随便写，权限至少勾选 <b>projects</b>（要 push 代码）</li>"
            + "<li>提交后立刻把令牌复制下来，页面关掉就再也看不到</li>"
            + "<li>回到 GitUI 登录框，平台选 Gitee，把令牌粘进「访问令牌」</li>"
            + "</ol>"
            + "<p style='color:#8FB6C6;font-size:13px'>二、GitHub 个人访问令牌</p>"
            + "<ol>"
            + "<li>登录 github.com → 右上角头像 → <b>Settings</b></li>"
            + "<li>左侧最下面 <b>Developer settings → Personal access tokens</b></li>"
            + "<li>选择 <b>Tokens (classic) → Generate new token</b>，勾选 <b>repo</b> 权限</li>"
            + "<li>生成后复制（形如 ghp_ 开头的一长串）</li>"
            + "<li>回 GitUI，平台选 GitHub，粘贴令牌</li>"
            + "</ol>"
            + "<p style='color:#C9A37A'>注意：令牌等同密码，不要发给别人；泄露后到平台点撤销即可。</p>"
            + "</body></html>";

    private static final String SSH = "<html><body style=\"" + style() + "\">"
            + "<p style='color:#8FB6C6;font-size:13px'>一、在本机生成密钥（只需一次）</p>"
            + "<p>在 <b>PowerShell</b> 里执行：</p>"
            + "<p style='background:#11160F;padding:8px;font-family:Consolas'>ssh-keygen -t rsa -b 3072 -C \"你的邮箱\"</p>"
            + "<p>连续回车三次即可（第三次是口令，留空表示私钥不加密）。生成：<br>"
            + "<b>~/.ssh/id_rsa</b>（私钥，自己留着）、<b>~/.ssh/id_rsa.pub</b>（公钥，交给平台）。</p>"
            + "<p style='color:#8FB6C6;font-size:13px'>二、复制公钥</p>"
            + "<p style='background:#11160F;padding:8px;font-family:Consolas'>cd $env:USERPROFILE\\.ssh<br>"
            + "Get-Content id_rsa.pub | clip</p>"
            + "<p>注意 cmd 里不认 <b>~</b>，也没有 <b>cat</b>；用 PowerShell 或上面的命令。</p>"
            + "<p style='color:#8FB6C6;font-size:13px'>三、把公钥加到平台</p>"
            + "<p><b>Gitee</b>：设置 → 安全设置 → SSH 公钥 → 新建，粘贴公钥，确定。<br>"
            + "<b>GitHub</b>：Settings → SSH and GPG keys → New SSH key，粘贴后保存。</p>"
            + "<p style='color:#8FB6C6;font-size:13px'>四、验证</p>"
            + "<p style='background:#11160F;padding:8px;font-family:Consolas'>ssh -T git@gitee.com</p>"
            + "<p>看到 <b>successfully authenticated</b> 就成功了。</p>"
            + "<p style='color:#C9A37A'>在 GitUI 里：登录框切到「SSH 私钥」，选择 id_rsa，口令留空即可。<br>"
            + "新版 OpenSSH 格式的私钥 JGit 解析不了，程序会自动调用系统 git；"
            + "所以本机需要安装 git，否则 SSH 方式会推送失败。</p>"
            + "</body></html>";
}
