package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.data.Account;
import com.gitui.data.AccountStore;
import com.gitui.data.CryptoUtil;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.io.File;

/**
 * 凭据设置：登录之后仍可切换令牌 / SSH 私钥，并立即用于推送。
 */
public final class CredentialDialog {

    private CredentialDialog() {
    }

    public static void show(Component parent, Runnable onSaved) {
        final Account account = AppContext.account();
        if (account == null) {
            Ui.error(parent, "尚未登录", "请先登录后再设置凭据。");
            return;
        }
        if (account.isGuest()) {
            Ui.error(parent, "访客模式无法保存凭据",
                    "访客模式不会写入任何账号信息。请退出后使用令牌或 SSH 私钥登录，"
                            + "再回来配置远程推送凭据。");
            return;
        }

        Frame owner = (Frame) javax.swing.SwingUtilities.getWindowAncestor(parent);
        final JDialog dialog = new JDialog(owner, "推送凭据", true);
        dialog.setUndecorated(true);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(new Color(0x0C, 0x14, 0x0F));
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 34)),
                new EmptyBorder(22, 24, 18, 24)));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = Ui.title("推送凭据", 19);
        JLabel subtitle = Ui.muted(account.getPlatform() + " · " + account.getUsername()
                + " —— 令牌与私钥口令使用 AES-GCM 加密后仅保存在本机");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(4));
        head.add(subtitle);
        root.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        final JComboBox<String> authBox = Ui.comboBox(new String[]{"访问令牌 / 密码", "SSH 私钥"});
        authBox.setSelectedIndex(account.isSsh() ? 1 : 0);
        form.add(fieldLabel("认证方式"));
        form.add(Box.createVerticalStrut(5));
        form.add(field(authBox));
        form.add(Box.createVerticalStrut(6));
        JPanel helpRow = new JPanel();
        helpRow.setOpaque(false);
        helpRow.setLayout(new BoxLayout(helpRow, BoxLayout.X_AXIS));
        helpRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel help = Ui.label("不会生成令牌或公钥？点这里看步骤", 11, Font.PLAIN, Theme.ACCENT);
        help.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        help.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                HelpDialog.show(dialog, authBox.getSelectedIndex());
            }
        });
        helpRow.add(help);
        helpRow.add(Box.createHorizontalGlue());
        form.add(helpRow);
        form.add(Box.createVerticalStrut(12));

        final JPasswordField token = Ui.passwordField("在 GitHub / Gitee 生成的 Personal Access Token");
        final JPanel tokenRow = new JPanel();
        tokenRow.setOpaque(false);
        tokenRow.setLayout(new BoxLayout(tokenRow, BoxLayout.Y_AXIS));
        tokenRow.add(fieldLabel("访问令牌"));
        tokenRow.add(Box.createVerticalStrut(5));
        tokenRow.add(field(token));
        tokenRow.add(Box.createVerticalStrut(6));
        tokenRow.add(hint("推送需要 repo 权限；密码方式在开启两步验证后不可用。"));
        form.add(tokenRow);
        form.add(Box.createVerticalStrut(12));

        final JTextField keyPath = Ui.textField("~/.ssh/id_rsa");
        final JPasswordField passphrase = Ui.passwordField("私钥口令，没有口令可留空");
        final JPanel sshRow = new JPanel();
        sshRow.setOpaque(false);
        sshRow.setLayout(new BoxLayout(sshRow, BoxLayout.Y_AXIS));
        sshRow.add(fieldLabel("私钥文件"));
        sshRow.add(Box.createVerticalStrut(5));
        JPanel keyLine = new JPanel(new BorderLayout(8, 0));
        keyLine.setOpaque(false);
        keyLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        keyLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        keyLine.add(keyPath, BorderLayout.CENTER);
        PillButton browse = new PillButton("浏览", VectorIcons.Kind.FOLDER, PillButton.Style.GHOST);
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            File sshDir = new File(System.getProperty("user.home"), ".ssh");
            if (sshDir.isDirectory()) {
                chooser.setCurrentDirectory(sshDir);
            }
            if (chooser.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                keyPath.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        keyLine.add(browse, BorderLayout.EAST);
        sshRow.add(keyLine);
        sshRow.add(Box.createVerticalStrut(10));
        sshRow.add(fieldLabel("私钥口令（可选）"));
        sshRow.add(Box.createVerticalStrut(5));
        sshRow.add(field(passphrase));
        sshRow.add(Box.createVerticalStrut(6));
        sshRow.add(hint("支持 RSA / ECDSA；Ed25519 不受 JGit 支持时会自动回退系统 git。"));
        form.add(sshRow);

        keyPath.setText(account.getSshKeyPath() == null ? "" : account.getSshKeyPath());
        if (account.getPlainSecret() != null && !account.isSsh()) {
            token.setText(account.getPlainSecret());
        }

        final Runnable syncMode = () -> {
            boolean ssh = authBox.getSelectedIndex() == 1;
            tokenRow.setVisible(!ssh);
            sshRow.setVisible(ssh);
            form.revalidate();
            form.repaint();
        };
        authBox.addActionListener(e -> syncMode.run());
        syncMode.run();

        root.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        PillButton cancel = new PillButton("取消", PillButton.Style.GHOST);
        PillButton save = new PillButton("保存并应用", VectorIcons.Kind.CHECK, PillButton.Style.PRIMARY);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            try {
                saveCredential(account, authBox.getSelectedIndex() == 1,
                        new String(token.getPassword()), keyPath.getText().trim(),
                        new String(passphrase.getPassword()));
                dialog.dispose();
                AppContext.toast("凭据已保存，下次推送生效", true);
                if (onSaved != null) {
                    onSaved.run();
                }
            } catch (Exception error) {
                Ui.error(dialog, "保存失败", error.getMessage());
            }
        });
        actions.add(cancel);
        actions.add(save);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setSize(new Dimension(500, 430));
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

    private static void saveCredential(Account account, boolean ssh, String token,
                                       String keyPath, String passphrase) {
        if (ssh) {
            if (keyPath.isEmpty()) {
                throw new IllegalStateException("请填写或选择私钥文件。");
            }
            if (!new File(keyPath).isFile()) {
                throw new IllegalStateException("私钥文件不存在：" + keyPath);
            }
            account.setAuthType(Account.AUTH_SSH);
            account.setSshKeyPath(keyPath);
            account.setSecretEnc(passphrase.isEmpty() ? null : CryptoUtil.encrypt(passphrase));
            account.setSecretHash(passphrase.isEmpty() ? null : CryptoUtil.hashSecret(passphrase));
            account.setPlainSecret(null);
            account.setPassphrase(passphrase);
        } else {
            if (token.isEmpty()) {
                throw new IllegalStateException("请填写访问令牌。");
            }
            account.setAuthType(Account.AUTH_TOKEN);
            account.setSshKeyPath(null);
            account.setSecretEnc(CryptoUtil.encrypt(token));
            account.setSecretHash(CryptoUtil.hashSecret(token));
            account.setPlainSecret(token);
            account.setPassphrase("");
        }
        String problem = com.gitui.core.CredentialProbe.check(account);
        if (problem != null) {
            throw new IllegalStateException(problem);
        }
        if (account.getId() > 0) {
            AccountStore.update(account);
        } else {
            AccountStore.insert(account);
        }
        AppContext.setAccount(account);
        // 重新打开当前仓库，让 GitService 使用新的凭据
        File repoDir = AppContext.repoDir();
        if (repoDir != null) {
            AppContext.openRepository(repoDir, GitService.open(repoDir, account));
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.refreshRepoChrome();
            }
        }
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = Ui.muted(text);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel hint(String text) {
        JLabel label = Ui.label(text, 10, Font.PLAIN, Theme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JPanel field(JTextField input) {
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        wrapper.add(input, BorderLayout.CENTER);
        return wrapper;
    }

    private static JPanel field(JComboBox<String> input) {
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        wrapper.add(input, BorderLayout.CENTER);
        return wrapper;
    }

    private static JPanel field(JPasswordField input) {
        return field((JTextField) input);
    }
}
