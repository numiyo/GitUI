package com.gitui.ui;

import com.gitui.core.DiffUtil;
import com.gitui.core.GitService;
import com.gitui.ui.components.BackgroundPanel;
import com.gitui.ui.components.Badge;
import com.gitui.ui.components.VectorIcons;
import com.gitui.ui.components.WindowButton;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * 差异对比对话框：按行渲染新增 / 删除 / 上下文。
 */
public class DiffDialog extends JDialog {

    private final String title;
    private Point pressScreen;
    private Point pressLocation;

    private DiffDialog(Window owner, String title, GitService.TextDiff diff) {
        super(owner, "差异对比", ModalityType.APPLICATION_MODAL);
        this.title = title;
        setUndecorated(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(new Dimension(960, 660));
        setMinimumSize(new Dimension(720, 460));
        setLocationRelativeTo(owner);

        BackgroundPanel root = new BackgroundPanel(new BorderLayout());
        setContentPane(root);

        JPanel header = buildHeader(diff);
        root.add(header, BorderLayout.NORTH);

        if (diff == null || diff.binary || diff.result == null) {
            String note = diff == null ? "没有可显示的差异。"
                    : diff.note != null ? diff.note : "该文件无法以文本形式对比。";
            root.add(Ui.emptyState(VectorIcons.Kind.DIFF, "无法显示差异", note, null), BorderLayout.CENTER);
        } else {
            root.add(buildBody(diff), BorderLayout.CENTER);
        }

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        installDrag(header);
    }

    private JPanel buildHeader(GitService.TextDiff diff) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(16, 20, 8, 12));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel name = Ui.title(Ui.truncate(title, 90), 14);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(name);
        texts.add(Box.createVerticalStrut(5));
        JPanel meta = new JPanel();
        meta.setOpaque(false);
        meta.setLayout(new BoxLayout(meta, BoxLayout.X_AXIS));
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (diff != null && diff.result != null) {
            meta.add(new Badge("+" + diff.result.additions, Theme.SUCCESS));
            meta.add(Box.createHorizontalStrut(6));
            meta.add(new Badge("−" + diff.result.deletions, Theme.DANGER));
            meta.add(Box.createHorizontalStrut(8));
            if (diff.result.truncated) {
                meta.add(new Badge("已截断", Theme.WARNING));
            }
        } else {
            meta.add(new Badge("不可预览", Theme.WARNING));
        }
        texts.add(meta);
        wrap.add(texts, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        WindowButton close = new WindowButton(VectorIcons.Kind.CLOSE, true);
        close.addActionListener(e -> dispose());
        buttons.add(close);
        wrap.add(buttons, BorderLayout.EAST);
        return wrap;
    }

    private JScrollPane buildBody(GitService.TextDiff diff) {
        final List<DiffUtil.DiffLine> lines = diff.result.lines;
        JList<DiffUtil.DiffLine> list = new JList<>(lines.toArray(new DiffUtil.DiffLine[0]));
        list.setCellRenderer(new DiffCell());
        list.setFixedCellHeight(20);
        Color diffSurface = Theme.themeIndex == 1 ? new Color(0x08, 0x10, 0x1F) : Theme.PANEL_DARK_2;
        list.setBackground(diffSurface);
        list.setForeground(Theme.TEXT);
        list.setSelectionBackground(Theme.alpha(Theme.ACCENT, 75));
        list.setBorder(new EmptyBorder(4, 0, 8, 0));
        list.setFocusable(false);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 18)));
        scroll.getViewport().setBackground(diffSurface);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.getHorizontalScrollBar().setUnitIncrement(22);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        return scroll;
    }

    private void installDrag(Component component) {
        MouseAdapter handler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                pressScreen = e.getLocationOnScreen();
                pressLocation = getLocation();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressScreen == null) {
                    return;
                }
                Point now = e.getLocationOnScreen();
                setLocation(pressLocation.x + now.x - pressScreen.x,
                        pressLocation.y + now.y - pressScreen.y);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressScreen = null;
            }
        };
        installDrag(component, handler);
    }

    private void installDrag(Component component, MouseAdapter handler) {
        component.addMouseListener(handler);
        component.addMouseMotionListener(handler);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (child instanceof AbstractButton) {
                    continue;
                }
                installDrag(child, handler);
            }
        }
    }

    public static void showDiff(Component parent, String title, GitService.TextDiff diff) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        DiffDialog dialog = new DiffDialog(owner, title, diff);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    /**
     * 单行差异渲染器：行号 + 符号 + 内容。
     */
    private static final class DiffCell extends JComponent implements ListCellRenderer<DiffUtil.DiffLine> {

        private static final Font CODE = new Font("Consolas", Font.PLAIN, 12);
        private static final Font CODE_FALLBACK = new Font(Font.MONOSPACED, Font.PLAIN, 12);

        private DiffUtil.DiffLine line;
        private Color background = new Color(0x08, 0x10, 0x1F);

        @Override
        public Component getListCellRendererComponent(JList<? extends DiffUtil.DiffLine> list,
                                                      DiffUtil.DiffLine value, int index,
                                                      boolean selected, boolean focus) {
            this.line = value;
            if (value == null) {
                background = new Color(0x08, 0x10, 0x1F);
            } else if (selected) {
                background = new Color(0x26, 0x38, 0x2C);
            } else if (value.type == DiffUtil.DiffLine.ADD) {
                background = new Color(0x3D, 0xD6, 0x8C, 20);
            } else if (value.type == DiffUtil.DiffLine.DELETE) {
                background = new Color(0xFF, 0x6B, 0x81, 20);
            } else {
                background = new Color(0x08, 0x10, 0x1F);
            }
            return this;
        }

        private String text() {
            return line == null || line.text == null ? "" : line.text;
        }

        @Override
        public Dimension getPreferredSize() {
            Font font = chooseFont();
            FontMetrics fm = getFontMetrics(font);
            int width = 132 + fm.stringWidth(text()) + 24;
            return new Dimension(Math.max(width, 300), 20);
        }

        private Font chooseFont() {
            String text = text();
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) > 255) {
                    return CODE_FALLBACK;
                }
            }
            return CODE;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (line == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(background);
            g2.fillRect(0, 0, w, h);

            Color accent = line.type == DiffUtil.DiffLine.ADD ? Theme.SUCCESS
                    : line.type == DiffUtil.DiffLine.DELETE ? Theme.DANGER : Theme.MUTED;
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 150));
            g2.fillRect(0, 0, 3, h);

            Font font = chooseFont();
            g2.setFont(Theme.font(10));
            FontMetrics numFm = g2.getFontMetrics();
            g2.setColor(Theme.MUTED);
            String oldNo = line.oldNo > 0 ? String.valueOf(line.oldNo) : "";
            String newNo = line.newNo > 0 ? String.valueOf(line.newNo) : "";
            g2.drawString(oldNo, 52 - numFm.stringWidth(oldNo), h / 2 + numFm.getAscent() / 2 - 1);
            g2.drawString(newNo, 104 - numFm.stringWidth(newNo), h / 2 + numFm.getAscent() / 2 - 1);

            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            String sign = line.type == DiffUtil.DiffLine.ADD ? "+"
                    : line.type == DiffUtil.DiffLine.DELETE ? "−" : " ";
            g2.setColor(accent);
            g2.drawString(sign, 114, (h - fm.getHeight()) / 2 + fm.getAscent());

            Color textColor = line.type == DiffUtil.DiffLine.ADD ? new Color(0x9C, 0xF0, 0xC4)
                    : line.type == DiffUtil.DiffLine.DELETE ? new Color(0xFF, 0xB3, 0xC0)
                    : new Color(0xCB, 0xD5, 0xE8);
            g2.setColor(textColor);
            String text = line.text == null ? "" : line.text.replace("\t", "    ");
            g2.drawString(text, 132, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
