package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.data.Account;
import com.gitui.ui.components.PillButton;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;

/**
 * 推送认证失败且原因是「远程平台 ≠ 登录平台」时，给出两个可以点的一步操作。
 */
public final class PlatformFixDialog {

    private PlatformFixDialog() {
    }

    public static void show(Component parent, String message) {
        String text = message == null ? "" : message;
        boolean remoteIsGithub = text.contains("github.com");
        String target = remoteIsGithub ? "GitHub" : "Gitee";
        Account account = AppContext.account();
        String current = account == null ? "" : account.getPlatform();

        Window owner = javax.swing.SwingUtilities.getWindowAncestor(parent);
        final JDialog dialog = new JDialog(owner, "推送认证失败", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(new java.awt.Color(0x0A, 0x11, 0x0D));
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(255, 255, 255, 34)),
                new EmptyBorder(20, 22, 14, 22)));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = Ui.title("远程仓库和登录账号不是同一个平台", 17);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel body = Ui.label("<html><div style='width:440px;line-height:1.8'>"
                + "这个仓库的远程地址在 <b>" + target + "</b>，但你登录的是 <b>" + current + "</b> 账号，"
                + "令牌不能跨平台使用。<br>两种办法，选一种即可：</div></html>",
                12, Font.PLAIN, Theme.SUBTEXT);
        body.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(6));
        head.add(body);
        root.add(head, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        PillButton goRemote = new PillButton("去改远程地址", com.gitui.ui.components.VectorIcons.Kind.LINK,
                PillButton.Style.GHOST);
        goRemote.addActionListener(e -> {
            dialog.dispose();
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.openScreen(MainFrame.Screen.REMOTE);
            }
        });
        PillButton relogin = new PillButton("改用 " + target + " 账号登录", com.gitui.ui.components.VectorIcons.Kind.KEY,
                PillButton.Style.PRIMARY);
        relogin.addActionListener(e -> {
            dialog.dispose();
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.logout();
            }
        });
        PillButton close = new PillButton("关闭", PillButton.Style.GHOST);
        close.addActionListener(e -> dialog.dispose());
        actions.add(close);
        actions.add(goRemote);
        actions.add(relogin);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setSize(Math.max(520, dialog.getWidth()), dialog.getHeight());
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "close");
        dialog.getRootPane().getActionMap().put("close", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dialog.dispose();
            }
        });
        dialog.setVisible(true);
    }
}
