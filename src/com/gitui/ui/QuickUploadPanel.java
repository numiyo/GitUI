package com.gitui.ui;

import com.gitui.AppContext;
import com.gitui.core.GitService;
import com.gitui.core.SmartAssistant;
import com.gitui.ui.components.GlassPanel;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.TransferHandler;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 快速上传：克隆/拉取自己的仓库，把本地文件夹拖进来，一键提交并推送。
 * 面向“改完代码直接上传”的高频场景。
 */
public class QuickUploadPanel extends JPanel implements ScreenPanel {

    private final JLabel repoLabel = Ui.title("尚未选择仓库", 15);
    private final JLabel repoPath = Ui.muted("可以先克隆自己的仓库，或在「仓库管理」中打开本地仓库");
    private final JLabel dropHint = Ui.label("把要上传的文件夹或文件拖到这里", 14, Font.BOLD, Theme.TEXT);
    private final JLabel dropSub = Ui.muted("支持整个文件夹（会拷贝到仓库根目录下）与单个文件");
    private final JTextArea logArea = Ui.textArea("");
    private final JTextArea messageArea = Ui.textArea("这次改了什么？留空会自动生成");
    private final List<File> pending = new ArrayList<File>();
    private final JLabel pendingLabel = Ui.muted("还没有拖入文件");

    public QuickUploadPanel() {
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
        texts.add(Ui.title("快速上传", 22));
        texts.add(Box.createVerticalStrut(4));
        texts.add(Ui.sub("拉取我的仓库 → 拖入改好的文件夹 → 一键提交并推送"));
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton clone = new PillButton("克隆我的仓库", VectorIcons.Kind.DOWNLOAD, PillButton.Style.SOFT);
        clone.addActionListener(e -> cloneRepo());
        PillButton pull = new PillButton("拉取最新", VectorIcons.Kind.REFRESH, PillButton.Style.GHOST);
        pull.addActionListener(e -> pull());
        actions.add(clone);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(pull);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints top = new GridBagConstraints();
        top.gridx = 0;
        top.gridy = 0;
        top.weightx = 0.56;
        top.weighty = 1;
        top.fill = GridBagConstraints.BOTH;
        top.insets = new Insets(0, 0, 0, 14);
        body.add(buildDropCard(), top);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0.44;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        body.add(buildUploadCard(), right);
        return body;
    }

    private JPanel buildDropCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(repoLabel);
        title.add(Box.createVerticalStrut(3));
        title.add(repoPath);
        card.add(title, BorderLayout.NORTH);

        JPanel zone = new JPanel(new GridBagLayout());
        zone.setBackground(new Color(255, 255, 255, 8));
        zone.setBorder(BorderFactory.createDashedBorder(new Color(255, 255, 255, 60), 2f, 6f, 6f, true));
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(VectorIcons.icon(VectorIcons.Kind.UPLOAD, 42, Theme.ACCENT));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        dropHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        dropSub.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(icon);
        inner.add(Box.createVerticalStrut(10));
        inner.add(dropHint);
        inner.add(Box.createVerticalStrut(6));
        inner.add(dropSub);
        inner.add(Box.createVerticalStrut(16));
        PillButton browse = new PillButton("选择文件夹", VectorIcons.Kind.FOLDER, PillButton.Style.SOFT);
        browse.setAlignmentX(Component.CENTER_ALIGNMENT);
        browse.addActionListener(e -> chooseFolder());
        inner.add(browse);
        zone.add(inner);
        zone.setTransferHandler(new DropHandler());
        card.add(zone, BorderLayout.CENTER);

        pendingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(pendingLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildUploadCard() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.add(Ui.cardHeader("提交并推送", "提交说明可留空，由本地助手生成"), BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 34)));
        messageScroll.getViewport().setBackground(Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2);
        messageScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageScroll.setPreferredSize(new Dimension(0, 92));
        messageScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        center.add(messageScroll);
        center.add(Box.createVerticalStrut(8));

        PillButton smart = new PillButton("智能生成说明", VectorIcons.Kind.SPARK, PillButton.Style.GHOST);
        smart.setAlignmentX(Component.LEFT_ALIGNMENT);
        smart.addActionListener(e -> fillMessage());
        center.add(smart);
        center.add(Box.createVerticalStrut(10));

        logArea.setEditable(false);
        logArea.setFont(Theme.font(11));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 24)));
        logScroll.getViewport().setBackground(Theme.themeIndex == 1 ? new Color(0x0C, 0x12, 0x1B) : Theme.PANEL_DARK_2);
        logScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(logScroll);

        card.add(center, BorderLayout.CENTER);

        PillButton upload = new PillButton("提交并推送", VectorIcons.Kind.UPLOAD, PillButton.Style.PRIMARY);
        upload.addActionListener(e -> upload());
        card.add(upload, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void onShow() {
        File dir = AppContext.repoDir();
        if (dir == null) {
            repoLabel.setText("尚未选择仓库");
            repoPath.setText("先点右上角「克隆我的仓库」，或在「仓库管理」中打开本地仓库");
        } else {
            repoLabel.setText(dir.getName());
            repoPath.setText(dir.getAbsolutePath());
        }
        pendingLabel.setText(pending.isEmpty() ? "还没有拖入文件" : "已拖入 " + pending.size() + " 项，等待上传");
    }

    // ------------------------------------------------------------------ 克隆 / 拉取

    private void cloneRepo() {
        JTextField urlField = Ui.textField("https://gitee.com/用户名/仓库.git");
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(Ui.muted("远程仓库地址（HTTPS 或 SSH）"), BorderLayout.NORTH);
        panel.add(urlField, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(this, panel, "克隆我的仓库",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        final String url = urlField.getText().trim();
        if (url.isEmpty()) {
            AppContext.toast("请填写仓库地址", false);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择克隆到哪个文件夹的父目录");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String name = url.substring(url.lastIndexOf('/') + 1);
        if (name.endsWith(".git")) {
            name = name.substring(0, name.length() - 4);
        }
        final File target = new File(chooser.getSelectedFile(), name);
        appendLog("开始克隆 " + url + " → " + target.getAbsolutePath());
        TaskRunner.runScoped("克隆仓库", this, target.getAbsolutePath(),
                () -> GitService.cloneRepository(url, target, AppContext.account(), null),
                service -> {
                    AppContext.openRepository(target, service);
                    appendLog("克隆完成：" + target.getAbsolutePath());
                    onShow();
                    MainFrame frame = AppContext.mainFrame();
                    if (frame != null) {
                        frame.refreshRepoChrome();
                    }
                    AppContext.toast("仓库已克隆，可以拖入文件夹了", true);
                },
                error -> {
                    appendLog("克隆失败：" + error.getMessage());
                    Ui.error(this, "克隆失败", error.getMessage());
                });
    }

    private void pull() {
        final GitService git = AppContext.git();
        if (git == null) {
            Ui.error(this, "尚未打开仓库", "请先克隆或打开一个仓库。");
            return;
        }
        appendLog("开始拉取远程更新…");
        TaskRunner.run("拉取更新", this, () -> {
            git.fetch(null);
            return git.pull(null);
        }, result -> {
            appendLog("拉取完成：" + result);
            AppContext.toast("已拉取最新代码", true);
            onShow();
        }, error -> {
            appendLog("拉取失败：" + error.getMessage());
            Ui.error(this, "拉取失败", error.getMessage());
        });
    }

    // ------------------------------------------------------------------ 拖放

    private final class DropHandler extends TransferHandler {
        @Override
        public boolean canImport(TransferSupport support) {
            return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
        }

        @Override
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) {
                return false;
            }
            try {
                Transferable transferable = support.getTransferable();
                @SuppressWarnings("unchecked")
                List<File> files = (List<File>) transferable.getTransferData(DataFlavor.javaFileListFlavor);
                accept(files);
                return true;
            } catch (Exception e) {
                AppContext.toast("拖入失败：" + e.getMessage(), false);
                return false;
            }
        }
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择要上传的文件夹");
        chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            List<File> files = new ArrayList<File>();
            for (File file : chooser.getSelectedFiles()) {
                files.add(file);
            }
            accept(files);
        }
    }

    private void accept(List<File> files) {
        if (AppContext.repoDir() == null) {
            Ui.error(this, "尚未打开仓库", "请先克隆或打开一个仓库，再把文件拖进来。");
            return;
        }
        pending.clear();
        pending.addAll(files);
        StringBuilder text = new StringBuilder("已拖入 ").append(files.size()).append(" 项：");
        for (int i = 0; i < files.size() && i < 3; i++) {
            text.append(files.get(i).getName()).append(i < Math.min(3, files.size()) - 1 ? "、" : "");
        }
        pendingLabel.setText(text.toString());
        appendLog("待上传：" + text);
    }

    // ------------------------------------------------------------------ 上传

    private void fillMessage() {
        final GitService git = AppContext.git();
        if (git == null) {
            return;
        }
        TaskRunner.run("分析变更", this, () -> {
            StringBuilder out = new StringBuilder();
            if (!pending.isEmpty()) {
                out.append("feat: 更新 ").append(pending.size()).append(" 个本地文件\n\n");
                for (int i = 0; i < pending.size() && i < 5; i++) {
                    out.append("- ").append(pending.get(i).getName()).append('\n');
                }
            }
            String extra = SmartAssistant.suggestMessage(git);
            if (!extra.isEmpty()) {
                if (out.length() > 0) {
                    out.append('\n');
                }
                out.append(extra);
            }
            return out.toString();
        }, text -> messageArea.setText(text.trim()));
    }

    private void upload() {
        final GitService git = AppContext.git();
        final File repoDir = AppContext.repoDir();
        if (git == null || repoDir == null) {
            Ui.error(this, "尚未打开仓库", "请先克隆或打开一个仓库。");
            return;
        }
        final List<File> files = new ArrayList<File>(pending);
        String message = messageArea.getText().trim();
        final String commitMessage = message.isEmpty()
                ? "chore: 上传本地文件 " + new SimpleDateFormat("MM-dd HH:mm").format(new Date())
                : message;
        appendLog("开始复制文件并提交…");
        TaskRunner.run("上传到仓库", this, () -> {
            List<String> copied = new ArrayList<String>();
            for (File file : files) {
                copyInto(repoDir, file, copied);
            }
            git.stageAll();
            String hash = git.commit(commitMessage, false);
            String pushResult = null;
            try {
                pushResult = git.push(false, null);
            } catch (Exception e) {
                pushResult = "推送失败：" + e.getMessage()
                    + "\n可点击窗口右上角「凭据」补充访问令牌或 SSH 私钥后重试。";
            }
            return new UploadResult(copied, hash, pushResult);
        }, result -> {
            appendLog("复制 " + result.copied.size() + " 个文件");
            appendLog("提交成功：" + result.hash);
            appendLog(result.pushResult == null ? "推送完成" : result.pushResult);
            pending.clear();
            pendingLabel.setText("上传完成，可以继续拖入下一批");
            messageArea.setText("");
            boolean pushed = result.pushResult == null;
            AppContext.toast(pushed ? "已提交并推送" : "已提交，但推送失败", pushed);
            if (!pushed && result.pushResult != null && result.pushResult.contains("远程地址是")) {
                PlatformFixDialog.show(this, result.pushResult);
            }
            MainFrame frame = AppContext.mainFrame();
            if (frame != null) {
                frame.refreshRepoChrome();
            }
        }, error -> {
            appendLog("上传失败：" + error.getMessage());
            Ui.error(this, "上传失败", error.getMessage());
        });
    }

    private void copyInto(File repoDir, File source, List<String> copied) throws Exception {
        File target = new File(repoDir, source.getName());
        if (source.equals(repoDir)) {
            return;
        }
        if (source.isDirectory()) {
            copyDir(source, target, copied, repoDir);
        } else {
            copyFile(source, target, copied, repoDir);
        }
    }

    private void copyDir(File source, File target, List<String> copied, File repoDir) throws Exception {
        if (source.getName().equals(".git")) {
            return;
        }
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File dest = new File(target, child.getName());
            if (child.isDirectory()) {
                copyDir(child, dest, copied, repoDir);
            } else {
                copyFile(child, dest, copied, repoDir);
            }
        }
    }

    private void copyFile(File source, File dest, List<String> copied, File repoDir) throws Exception {
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("无法创建目录：" + parent);
        }
        Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        copied.add(repoDir.toURI().relativize(dest.toURI()).getPath());
    }

    private void appendLog(String line) {
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
        logArea.append("[" + time + "] " + line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private static final class UploadResult {
        final List<String> copied;
        final String hash;
        final String pushResult;

        UploadResult(List<String> copied, String hash, String pushResult) {
            this.copied = copied;
            this.hash = hash;
            this.pushResult = pushResult;
        }
    }
}
