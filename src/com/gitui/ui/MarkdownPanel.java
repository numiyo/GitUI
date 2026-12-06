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
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * README 工作室：本地 Markdown 编辑器 + 实时预览 + 一键提交推送。
 * 支持标题、粗体、代码块、列表、表格、图片插入与排版整理。
 */
public class MarkdownPanel extends JPanel implements ScreenPanel {

    private final JTextArea editor = new JTextArea();
    private final JEditorPane preview = new JEditorPane();
    private final JLabel pathLabel = Ui.muted("请先打开或克隆仓库");
    private final JLabel statLabel = Ui.muted("");
    private File readme;
    private Timer refreshTimer;

    public MarkdownPanel() {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(4, 2, 2, 2));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        startRefreshTimer();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Ui.title("README 工作室", 22));
        texts.add(Box.createVerticalStrut(4));
        texts.add(pathLabel);
        header.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        PillButton tidy = new PillButton("整理排版", VectorIcons.Kind.SPARK, PillButton.Style.GHOST);
        tidy.addActionListener(e -> tidy());
        final PillButton sign = new PillButton("署名 GitUI", VectorIcons.Kind.CHECK, PillButton.Style.GHOST);
        sign.setToolTipText("在 README 末尾加一行「本仓库使用 GitUI 进行版本管理」");
        sign.addActionListener(e -> {
            boolean on = !"true".equals(com.gitui.data.Db.getSetting("readme.signature", "false"));
            com.gitui.data.Db.putSetting("readme.signature", String.valueOf(on));
            sign.setText(on ? "已署名 GitUI" : "署名 GitUI");
            sign.setForeground(on ? Theme.ACCENT : Theme.SUBTEXT);
            String text = editor.getText();
            if (on) {
                editor.setText(com.gitui.core.ReadmeSignature.apply(text));
            } else {
                editor.setText(com.gitui.core.ReadmeSignature.remove(text));
            }
            refreshPreview();
        });
        if ("true".equals(com.gitui.data.Db.getSetting("readme.signature", "false"))) {
            sign.setText("已署名 GitUI");
            sign.setForeground(Theme.ACCENT);
        }
        PillButton commit = new PillButton("保存并提交", VectorIcons.Kind.CHECK, PillButton.Style.SOFT);
        commit.addActionListener(e -> saveAndCommit());
        actions.add(statLabel);
        actions.add(Box.createHorizontalStrut(12));
        actions.add(sign);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(tidy);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(commit);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 10));
        card.radius(18).tint(20);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.add(buildToolbar(), BorderLayout.NORTH);

        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        editor.setTabSize(2);
        editor.setLineWrap(true);
        editor.setWrapStyleWord(true);
        editor.setForeground(Theme.TEXT);
        editor.setBackground(new Color(0x0C, 0x14, 0x0F));
        editor.setCaretColor(Theme.TEXT);
        editor.setBorder(new EmptyBorder(10, 12, 10, 12));

        preview.setEditable(false);
        preview.setContentType("text/html");
        preview.setEditorKit(new HTMLEditorKit());
        preview.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        preview.setBackground(new Color(0x0C, 0x14, 0x0F));
        preview.setBorder(new EmptyBorder(10, 12, 10, 12));

        JScrollPane left = new JScrollPane(editor);
        left.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 26)));
        left.getViewport().setBackground(new Color(0x0C, 0x14, 0x0F));
        JScrollPane right = new JScrollPane(preview);
        right.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 26)));
        right.getViewport().setBackground(new Color(0x0C, 0x14, 0x0F));

        JPanel columns = new JPanel(new GridLayout(1, 2, 12, 0));
        columns.setOpaque(false);
        columns.add(labelled("Markdown 源码", left));
        columns.add(labelled("实时预览", right));
        card.add(columns, BorderLayout.CENTER);

        JLabel hint = Ui.muted("提示：图片会被复制到仓库 assets/ 目录，使用相对路径引用；"
                + "「整理排版」只规范标题层级与空行，不改写任何文字。");
        card.add(hint, BorderLayout.SOUTH);
        return card;
    }

    private JPanel labelled(String title, JScrollPane scroll) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(Ui.muted(title), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel();
        bar.setOpaque(false);
        bar.setLayout(new BoxLayout(bar, BoxLayout.X_AXIS));
        addTool(bar, "H1", "# ");
        addTool(bar, "H2", "## ");
        addTool(bar, "H3", "### ");
        addTool(bar, "粗体", "**加粗文字**");
        addTool(bar, "代码", "~~~java\n\n~~~");
        addTool(bar, "列表", "- ");
        addTool(bar, "引用", "> ");
        addTool(bar, "链接", "[文字](https://)");
        addTool(bar, "表格", "| 列 1 | 列 2 |\n| --- | --- |\n| 值 | 值 |");
        PillButton image = new PillButton("插入图片", VectorIcons.Kind.FILE, PillButton.Style.GHOST);
        image.addActionListener(e -> insertImage());
        bar.add(image);
        bar.add(Box.createHorizontalGlue());
        return bar;
    }

    private void addTool(JPanel bar, String label, String snippet) {
        PillButton button = new PillButton(label, PillButton.Style.GHOST);
        button.setFont(Theme.font(11));
        button.addActionListener(e -> insert(snippet));
        bar.add(button);
        bar.add(Box.createHorizontalStrut(4));
    }

    private void insert(String snippet) {
        int start = editor.getSelectionStart();
        editor.replaceSelection(snippet);
        editor.requestFocusInWindow();
        editor.setCaretPosition(start + snippet.length());
    }

    @Override
    public void onShow() {
        File dir = AppContext.repoDir();
        if (dir == null) {
            readme = null;
            pathLabel.setText("先在「快速上传」克隆仓库，或在「仓库管理」打开本地仓库");
            editor.setText("");
            preview.setText(html("<p>尚未打开仓库。</p>"));
            return;
        }
        readme = new File(dir, "README.md");
        pathLabel.setText(readme.getAbsolutePath());
        try {
            if (readme.isFile()) {
                editor.setText(new String(Files.readAllBytes(readme.toPath()), StandardCharsets.UTF_8));
            } else {
                editor.setText("# " + dir.getName() + "\n\n项目简介\n\n## 功能特性\n\n- \n\n"
                        + "## 快速开始\n\n~~~bash\n\n~~~\n\n## 截图\n\n");
            }
        } catch (Exception e) {
            Ui.error(this, "读取失败", e.getMessage());
        }
        editor.setCaretPosition(0);
        refreshPreview();
    }

    private void startRefreshTimer() {
        refreshTimer = new Timer(400, e -> refreshPreview());
        refreshTimer.setRepeats(false);
        editor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refreshTimer.restart();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refreshTimer.restart();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refreshTimer.restart();
            }
        });
    }

    private void refreshPreview() {
        String text = editor.getText();
        statLabel.setText(text.split("\n", -1).length + " 行 · " + text.length() + " 字");
        preview.setText(html(Markdown.toHtml(text, AppContext.repoDir())));
        preview.setCaretPosition(0);
    }

    private String html(String body) {
        return "<html><head><style>"
                + "body{font-family:'Microsoft YaHei',sans-serif;color:#F2EEE6;background:#0D110F;"
                + "font-size:13px;line-height:1.9;margin:14px 16px;}"
                + "h1{font-family:'SimSun',serif;font-size:23px;color:#F2EEE6;font-weight:bold;"
                + "border-bottom:1px solid #2C332C;padding-bottom:8px;letter-spacing:1px;}"
                + "h2{font-family:'SimSun',serif;font-size:18px;color:#F2EEE6;margin-top:22px;}"
                + "h3{font-family:'SimSun',serif;font-size:15px;color:#D8D2C6;}"
                + "p{margin:10px 0;color:#C9C3B8;}"
                + "code{background:#151A15;color:#A9C4A2;font-family:Consolas;font-size:12px;}"
                + "pre{background:#11160F;color:#C9D4C4;padding:12px;font-family:Consolas;"
                + "font-size:12px;border-left:2px solid #3A463A;}"
                + "blockquote{border-left:2px solid #A9C4A2;color:#9E988C;margin-left:0;"
                + "padding-left:12px;font-style:italic;}"
                + "a{color:#A9C4A2;} li{color:#C9C3B8;margin:4px 0;}"
                + "table{border-collapse:collapse;} td{border:1px solid #2C332C;padding:5px 10px;}"
                + "hr{border:none;border-top:1px solid #2C332C;}"
                + "img{max-width:100%;}"
                + "</style></head><body>" + body + "</body></html>";
    }

    // ------------------------------------------------------------------ 操作

    private void insertImage() {
        File dir = AppContext.repoDir();
        if (dir == null) {
            Ui.error(this, "尚未打开仓库", "请先打开或克隆仓库。");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择要插入的图片");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File source = chooser.getSelectedFile();
        try {
            File assets = new File(dir, "assets");
            if (!assets.exists() && !assets.mkdirs()) {
                throw new IllegalStateException("无法创建 assets 目录");
            }
            File target = new File(assets, source.getName());
            Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            insert("![ " + source.getName() + " ](assets/" + source.getName() + ")\n");
            AppContext.toast("图片已复制到 assets/ 并插入", true);
        } catch (Exception e) {
            Ui.error(this, "插入图片失败", e.getMessage());
        }
    }

    private void tidy() {
        String before = editor.getText();
        String after = SmartAssistant.tidy(before);
        if (after.equals(before)) {
            AppContext.toast("排版已经很整齐了", true);
            return;
        }
        editor.setText(after);
        refreshPreview();
        AppContext.toast("已整理标题层级、空行与列表符号", true);
    }

    private void saveAndCommit() {
        File dir = AppContext.repoDir();
        if (dir == null || readme == null) {
            Ui.error(this, "尚未打开仓库", "请先打开或克隆仓库。");
            return;
        }
        final GitService git = AppContext.git();
        boolean signed = "true".equals(com.gitui.data.Db.getSetting("readme.signature", "false"));
        final String content = signed
                ? com.gitui.core.ReadmeSignature.apply(editor.getText()).replace("\r\n", "\n")
                : editor.getText().replace("\r\n", "\n");
        final String message = "docs(readme): 更新项目说明";
        try {
            Files.write(readme.toPath(), content.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Ui.error(this, "保存失败", e.getMessage());
            return;
        }
        if (git == null) {
            AppContext.toast("README 已保存", true);
            return;
        }
        TaskRunner.run("保存并提交 README", this, () -> {
            git.stage(java.util.Collections.singletonList("README.md"));
            String hash = git.commit(message, false);
            String push;
            try {
                push = git.push(false, null);
            } catch (Exception e) {
                push = "推送失败：" + e.getMessage()
                    + "\n可点击窗口右上角「凭据」补充访问令牌或 SSH 私钥后重试。";
            }
            return "提交 " + hash.substring(0, 7) + "，" + push;
        }, result -> {
            boolean pushed = !result.contains("推送失败");
            AppContext.toast(pushed ? "README 已提交并推送" : "已提交，但推送失败", pushed);
            if (!pushed && result.contains("远程地址是")) {
                PlatformFixDialog.show(this, result);
                return;
            }
            Ui.info(this, pushed ? "完成" : "已提交、推送未成功",
                    "README.md 已提交并尝试推送：\n" + result);
        }, error -> Ui.error(this, "提交失败", error.getMessage()));
    }

    /** 极简 Markdown → HTML 渲染器，够用且不引入依赖。 */
    static final class Markdown {

        static String toHtml(String text, File repoDir) {
            StringBuilder out = new StringBuilder();
            String[] lines = text.replace("\r\n", "\n").split("\n", -1);
            boolean inCode = false;
            boolean inList = false;
            for (String raw : lines) {
                String line = raw;
                String trimmed = line.trim();
                if (trimmed.startsWith("~~~") || trimmed.startsWith(FENCE)) {
                    if (!inCode) {
                        inCode = true;
                        closeList(out, inList);
                        inList = false;
                        out.append("<pre>");
                    } else {
                        inCode = false;
                        out.append("</pre>");
                    }
                    continue;
                }
                if (inCode) {
                    out.append(escape(line)).append('\n');
                    continue;
                }
                if (trimmed.isEmpty()) {
                    closeList(out, inList);
                    inList = false;
                    continue;
                }
                if (trimmed.startsWith("#")) {
                    int level = 0;
                    while (level < trimmed.length() && trimmed.charAt(level) == '#') {
                        level++;
                    }
                    closeList(out, inList);
                    inList = false;
                    out.append("<h").append(level).append('>')
                            .append(inline(trimmed.substring(level).trim(), repoDir))
                            .append("</h").append(level).append(">");
                    continue;
                }
                if (trimmed.startsWith(">")) {
                    closeList(out, inList);
                    inList = false;
                    out.append("<blockquote>").append(inline(trimmed.substring(1).trim(), repoDir))
                            .append("</blockquote>");
                    continue;
                }
                if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                    if (!inList) {
                        out.append("<ul>");
                        inList = true;
                    }
                    out.append("<li>").append(inline(trimmed.substring(2).trim(), repoDir)).append("</li>");
                    continue;
                }
                if (trimmed.matches("^\\d+[.)]\\s+.*")) {
                    closeList(out, inList);
                    inList = false;
                    out.append("<p>").append(inline(trimmed, repoDir)).append("</p>");
                    continue;
                }
                if (trimmed.startsWith("|")) {
                    closeList(out, inList);
                    inList = false;
                    out.append("<p style='font-family:Consolas'>")
                            .append(escape(trimmed)).append("</p>");
                    continue;
                }
                if ("---".equals(trimmed) || "***".equals(trimmed)) {
                    closeList(out, inList);
                    inList = false;
                    out.append("<hr/>");
                    continue;
                }
                closeList(out, inList);
                inList = false;
                out.append("<p>").append(inline(trimmed, repoDir)).append("</p>");
            }
            if (inCode) {
                out.append("</pre>");
            }
            closeList(out, inList);
            return out.toString();
        }

        private static final String FENCE = "\u0060\u0060\u0060";

        private static void closeList(StringBuilder out, boolean inList) {
            if (inList) {
                out.append("</ul>");
            }
        }

        private static String inline(String text, File repoDir) {
            String value = escape(text);
            value = value.replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>");
            value = value.replaceAll("\\*(.+?)\\*", "<i>$1</i>");
            value = value.replaceAll("~(.+?)~", "<code>$1</code>");
            java.util.regex.Matcher image = java.util.regex.Pattern
                    .compile("!\\[(.*?)\\]\\((.*?)\\)").matcher(value);
            StringBuffer buffer = new StringBuffer();
            while (image.find()) {
                String alt = image.group(1);
                String src = image.group(2);
                String resolved = src;
                if (repoDir != null && !src.startsWith("http") && !src.startsWith("file:")) {
                    resolved = new File(repoDir, src).toURI().toString();
                }
                image.appendReplacement(buffer, "<br/><img src='" + resolved + "' alt='" + alt
                        + "' style='max-width:100%'/><br/>");
            }
            image.appendTail(buffer);
            value = buffer.toString();
            value = value.replaceAll("\\[(.*?)\\]\\((.*?)\\)", "<a href='$2'>$1</a>");
            return value;
        }

        private static String escape(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
