package com.gitui.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.gitui.ui.components.IconBadge;
import com.gitui.ui.components.PillButton;
import com.gitui.ui.components.VectorIcons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 通用 UI 工具：外观初始化、标签、表格、输入框与对话框。
 */
public final class Ui {

    private Ui() {
    }

    public static void setupLookAndFeel() {
        try {
            UIManager.setLookAndFeel(new FlatDarkLaf());
        } catch (Exception ignored) {
        }
        UIManager.put("defaultFont", Theme.FONT);
        UIManager.put("Component.arc", 12);
        UIManager.put("TextComponent.arc", 11);
        UIManager.put("Button.arc", 11);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.arrowType", "chevron");
        UIManager.put("Component.focusColor", Theme.mix(Theme.ACCENT, new Color(0x0C, 0x14, 0x0F), 0.35f));
        UIManager.put("Slider.trackColor", Theme.alpha(Theme.ACCENT, 90));
        UIManager.put("Slider.thumbColor", Theme.ACCENT);
        UIManager.put("Slider.focusedThumbColor", Theme.mix(Theme.ACCENT, Color.WHITE, 0.16f));
        UIManager.put("Slider.hoverThumbColor", Theme.mix(Theme.ACCENT, Color.WHITE, 0.10f));
        UIManager.put("Component.borderColor", new Color(255, 255, 255, 36));
        UIManager.put("Component.disabledBorderColor", new Color(255, 255, 255, 16));

        UIManager.put("TextField.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("TextField.foreground", Theme.TEXT);
        UIManager.put("TextField.placeholderForeground", new Color(0x5C, 0x6A, 0x88));
        UIManager.put("TextField.borderColor", new Color(0x26, 0x2C, 0x28));
        UIManager.put("TextField.focusedBorderColor", Theme.ACCENT);
        UIManager.put("TextField.selectionBackground", new Color(0x33, 0x44, 0x39));
        UIManager.put("PasswordField.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("PasswordField.foreground", Theme.TEXT);
        UIManager.put("PasswordField.borderColor", new Color(0x26, 0x2C, 0x28));
        UIManager.put("PasswordField.focusedBorderColor", Theme.ACCENT);
        UIManager.put("PasswordField.selectionBackground", new Color(0x33, 0x44, 0x39));
        UIManager.put("TextArea.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("TextArea.foreground", Theme.TEXT);
        UIManager.put("TextArea.selectionBackground", new Color(0x33, 0x44, 0x39));
        UIManager.put("TextPane.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("EditorPane.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("ComboBox.background", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("ComboBox.foreground", Theme.TEXT);
        UIManager.put("ComboBox.buttonBackground", new Color(0x0C, 0x14, 0x0F));
        UIManager.put("ComboBox.buttonArrowColor", Theme.SUBTEXT);
        UIManager.put("ComboBox.selectionBackground", new Color(0x26, 0x38, 0x2C));
        UIManager.put("ComboBox.selectionForeground", Theme.TEXT);
        UIManager.put("ComboBox.popupBackground", new Color(0x10, 0x1A, 0x13));
        UIManager.put("CheckBox.foreground", Theme.TEXT);
        UIManager.put("CheckBox.icon.style", "filled");

        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBarUI", "com.gitui.ui.components.ThemeScrollBarUI");
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.thumb", new Color(255, 255, 255, 44));
        UIManager.put("ScrollBar.hoverThumbColor", new Color(255, 255, 255, 74));
        UIManager.put("ScrollBar.track", new Color(255, 255, 255, 6));
        UIManager.put("ScrollBar.trackArc", 999);

        UIManager.put("Table.background", new Color(0x0A, 0x11, 0x0D));
        UIManager.put("Table.foreground", Theme.TEXT);
        UIManager.put("Table.selectionBackground", new Color(0x26, 0x38, 0x2C));
        UIManager.put("Table.selectionForeground", Color.WHITE);
        UIManager.put("Table.gridColor", new Color(255, 255, 255, 12));
        UIManager.put("Table.rowHeight", 36);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("TableHeader.background", new Color(0x0A, 0x11, 0x0D));
        UIManager.put("TableHeader.foreground", Theme.SUBTEXT);
        UIManager.put("TableHeader.separatorColor", new Color(255, 255, 255, 20));
        UIManager.put("TableHeader.bottomSeparatorColor", new Color(255, 255, 255, 20));
        UIManager.put("TableHeader.height", 36);

        UIManager.put("List.background", new Color(0x0A, 0x11, 0x0D));
        UIManager.put("List.foreground", Theme.TEXT);
        UIManager.put("List.selectionBackground", new Color(0x26, 0x38, 0x2C));
        UIManager.put("List.selectionForeground", Color.WHITE);

        UIManager.put("ToolTip.background", new Color(0x16, 0x1B, 0x18));
        UIManager.put("ToolTip.foreground", Theme.TEXT);
        UIManager.put("ToolTip.borderColor", new Color(255, 255, 255, 40));

        UIManager.put("OptionPane.background", new Color(0x10, 0x1A, 0x13));
        UIManager.put("Panel.background", new Color(0x10, 0x1A, 0x13));
        UIManager.put("OptionPane.messageForeground", Theme.TEXT);
        UIManager.put("SplitPane.background", new Color(0x0A, 0x11, 0x0D));
        UIManager.put("SplitPaneDivider.gripColor", new Color(255, 255, 255, 30));

        UIManager.put("OptionPane.okButtonText", "确定");
        UIManager.put("OptionPane.cancelButtonText", "取消");
        UIManager.put("OptionPane.yesButtonText", "确定");
        UIManager.put("OptionPane.noButtonText", "取消");
        UIManager.put("FileChooser.openButtonText", "打开");
        UIManager.put("FileChooser.saveButtonText", "保存");
        UIManager.put("FileChooser.cancelButtonText", "取消");
        UIManager.put("FileChooser.newFolderButtonText", "新建文件夹");
        UIManager.put("FileChooser.folderNameLabelText", "文件夹名称：");
        UIManager.put("FileChooser.fileNameLabelText", "文件名：");
        UIManager.put("FileChooser.filesOfTypeLabelText", "文件类型：");
        UIManager.put("FileChooser.lookInLabelText", "当前位置：");
        UIManager.put("FileChooser.upFolderToolTipText", "上一级目录");
        UIManager.put("FileChooser.homeFolderToolTipText", "主目录");
        UIManager.put("FileChooser.newFolderToolTipText", "新建文件夹");

        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
    }

    public static void applyAccent() {
        UIManager.put("ScrollBarUI", "com.gitui.ui.components.ThemeScrollBarUI");
        Color field = Theme.themeIndex == 1 ? new Color(0x10, 0x16, 0x22) : new Color(0xFA, 0xFC, 0xFA);
        Color base = Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK;
        Color selected = Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 75 : 55);
        UIManager.put("Panel.background", Theme.PANEL_DARK_2);
        UIManager.put("OptionPane.background", Theme.PANEL_DARK_2);
        UIManager.put("OptionPane.messageForeground", Theme.TEXT);
        UIManager.put("TextField.background", field);
        UIManager.put("TextField.foreground", Theme.TEXT);
        UIManager.put("PasswordField.background", field);
        UIManager.put("PasswordField.foreground", Theme.TEXT);
        UIManager.put("TextArea.background", field);
        UIManager.put("TextArea.foreground", Theme.TEXT);
        UIManager.put("TextPane.background", field);
        UIManager.put("EditorPane.background", field);
        UIManager.put("ComboBox.background", field);
        UIManager.put("ComboBox.foreground", Theme.TEXT);
        UIManager.put("ComboBox.buttonBackground", field);
        UIManager.put("ComboBox.buttonArrowColor", Theme.SUBTEXT);
        UIManager.put("ComboBox.borderColor", Theme.alpha(Theme.ACCENT, 110));
        UIManager.put("ComboBox.popupBackground", field);
        UIManager.put("ScrollBar.thumb", Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 145 : 175));
        UIManager.put("ScrollBar.hoverThumbColor", Theme.mix(Theme.ACCENT, Color.WHITE, 0.16f));
        UIManager.put("ScrollBar.pressedThumbColor", Theme.ACCENT_DEEP);
        UIManager.put("ScrollBar.track", Theme.themeIndex == 1
                ? new Color(255, 255, 255, 10) : Theme.alpha(Theme.ACCENT, 24));
        UIManager.put("ScrollBar.trackColor", Theme.themeIndex == 1
                ? new Color(0x0A, 0x10, 0x18) : Theme.PANEL_DARK);
        UIManager.put("ComboBox.selectionBackground", selected);
        UIManager.put("ComboBox.selectionForeground", Theme.TEXT);
        UIManager.put("Table.background", base);
        UIManager.put("Table.foreground", Theme.TEXT);
        UIManager.put("Table.selectionBackground", selected);
        UIManager.put("Table.selectionForeground", Theme.TEXT);
        UIManager.put("TableHeader.background", base);
        UIManager.put("List.background", base);
        UIManager.put("List.foreground", Theme.TEXT);
        UIManager.put("List.selectionBackground", selected);
        UIManager.put("List.selectionForeground", Theme.TEXT);
        UIManager.put("Component.focusColor", Theme.mix(Theme.ACCENT, new Color(0x0C, 0x14, 0x0F), 0.35f));
        UIManager.put("TextField.focusedBorderColor", Theme.ACCENT);
        UIManager.put("PasswordField.focusedBorderColor", Theme.ACCENT);
        UIManager.put("ComboBox.focusedBorderColor", Theme.ACCENT);
    }

    public static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(size).deriveFont(style));
        label.setForeground(color);
        return label;
    }

    public static JLabel text(String text) {
        return label(text, 13, Font.PLAIN, Theme.TEXT);
    }

    public static JLabel strong(String text) {
        return label(text, 13, Font.BOLD, Theme.TEXT);
    }

    public static JLabel sub(String text) {
        return label(text, 12, Font.PLAIN, Theme.SUBTEXT);
    }

    public static JLabel muted(String text) {
        return label(text, 12, Font.PLAIN, Theme.MUTED);
    }

    public static JLabel title(String text, int size) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.serif(size, true));
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JPanel cardHeader(String title, String subtitle, JComponent... actions) {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(title(title, 16));
        if (subtitle != null && !subtitle.isEmpty()) {
            texts.add(Box.createVerticalStrut(4));
            texts.add(sub(subtitle));
        }
        panel.add(texts, BorderLayout.WEST);
        if (actions.length > 0) {
            JPanel right = new JPanel();
            right.setOpaque(false);
            right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
            for (int i = 0; i < actions.length; i++) {
                if (i > 0) {
                    right.add(Box.createHorizontalStrut(8));
                }
                right.add(actions[i]);
            }
            panel.add(right, BorderLayout.EAST);
        }
        return panel;
    }

    public static JPanel row(int gap, Component... components) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        for (int i = 0; i < components.length; i++) {
            if (i > 0) {
                panel.add(Box.createHorizontalStrut(gap));
            }
            panel.add(components[i]);
        }
        return panel;
    }

    public static JPanel column(int gap, Component... components) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (int i = 0; i < components.length; i++) {
            if (i > 0) {
                panel.add(Box.createVerticalStrut(gap));
            }
            panel.add(components[i]);
        }
        return panel;
    }

    public static JTextField textField(String placeholder) {
        JTextField field = new JTextField();
        field.setFont(Theme.font(13));
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.putClientProperty("JTextField.padding", new Insets(7, 11, 7, 11));
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT);
        return field;
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField field = new JPasswordField();
        field.setFont(Theme.font(13));
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.putClientProperty("JTextField.padding", new Insets(7, 11, 7, 11));
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT);
        return field;
    }

    public static JTextArea textArea(String placeholder) {
        JTextArea area = new JTextArea();
        area.setFont(Theme.font(13));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
        area.setForeground(Theme.TEXT);
        area.setCaretColor(Theme.TEXT);
        return area;
    }

    public static <T> JComboBox<T> comboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(Theme.font(13));
        box.setForeground(Theme.TEXT);
        box.putClientProperty("JComponent.roundRect", true);
        return box;
    }

    public static void styleTable(JTable table) {
        table.setFont(Theme.font(12));
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK);
        table.setSelectionBackground(Theme.alpha(Theme.ACCENT, 70));
        table.setSelectionForeground(Theme.TEXT);
        table.setRowHeight(37);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setBorder(BorderFactory.createEmptyBorder());
        table.setAutoCreateRowSorter(false);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setFont(Theme.font(12));
                setForeground(selected ? Theme.TEXT : Theme.TEXT);
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
            }
        };
        table.setDefaultRenderer(Object.class, renderer);
        table.setDefaultRenderer(Number.class, renderer);
        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.font(11).deriveFont(Font.BOLD));
        header.setForeground(Theme.SUBTEXT);
        header.setBackground(Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK);
        header.setPreferredSize(new Dimension(10, 36));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 22)));
    }

    public static void styleList(JList<?> list) {
        list.setBackground(Theme.themeIndex == 1 ? new Color(0x0A, 0x0F, 0x17) : Theme.PANEL_DARK);
        list.setForeground(Theme.TEXT);
        list.setFont(Theme.font(12));
        list.setSelectionBackground(new Color(0x26, 0x38, 0x2C));
        list.setSelectionForeground(Color.WHITE);
        list.setFixedCellHeight(40);
        list.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
    }

    public static JScrollPane scroll(JComponent view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.setUnitIncrement(24);
        bar.setBlockIncrement(120);
        return scroll;
    }

    public static JPanel emptyState(VectorIcons.Kind kind, String title, String subtitle, JComponent action) {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        IconBadge badge = new IconBadge(kind, 54);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = title(title, 15);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel s = sub(subtitle);
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(badge);
        box.add(Box.createVerticalStrut(14));
        box.add(t);
        box.add(Box.createVerticalStrut(6));
        box.add(s);
        if (action != null) {
            action.setAlignmentX(Component.CENTER_ALIGNMENT);
            box.add(Box.createVerticalStrut(16));
            box.add(action);
        }
        wrap.add(box);
        return wrap;
    }

    public static boolean confirm(Component parent, String title, String message) {
        Object[] options = {"确认", "取消"};
        int result = JOptionPane.showOptionDialog(parent, wrapMessage(message), title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        return result == 0;
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, wrapMessage(message), title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String title, String message) {
        String safeMessage = com.gitui.core.OperationLogger.redactSensitive(message);
        JOptionPane.showMessageDialog(parent, wrapMessage(safeMessage), title, JOptionPane.ERROR_MESSAGE);
    }

    private static JLabel wrapMessage(String message) {
        JLabel label = new JLabel("<html><body style='width:360px;font-family:sans-serif'>"
                + escape(message).replace("\n", "<br>") + "</body></html>");
        label.setForeground(Theme.TEXT);
        label.setFont(Theme.font(13));
        return label;
    }

    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static String formatDate(Date date, String pattern) {
        return date == null ? "" : new SimpleDateFormat(pattern).format(date);
    }

    public static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replace('\n', ' ').trim();
        return oneLine.length() <= max ? oneLine : oneLine.substring(0, Math.max(0, max - 1)) + "…";
    }

    public static GridBagConstraints gbc(int x, int y, int w, int h) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = w;
        c.gridheight = h;
        c.weightx = w > 0 ? 1 : 0;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(0, 0, 0, 0);
        return c;
    }

    public static JPanel transparent() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        return panel;
    }

    public static PillButton primary(String text, VectorIcons.Kind icon) {
        return new PillButton(text, icon, PillButton.Style.PRIMARY);
    }
}
