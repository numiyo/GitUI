package com.gitui.ui.components;

import com.gitui.ui.Theme;
import com.gitui.ui.Ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/**
 * 仪表盘统计卡片。
 */
public class StatCard extends GlassPanel {

    private final JLabel valueLabel = Ui.title("—", 26);
    private final JLabel hintLabel = Ui.muted(" ");

    public StatCard(String title, VectorIcons.Kind kind, Color accent) {
        this(title, kind, accent, null);
    }

    public StatCard(String title, VectorIcons.Kind kind, Color accent, String index) {
        super(new BorderLayout());
        radius(16).tint(26);
        setBorder(new EmptyBorder(13, 15, 12, 15));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
        IconBadge badge = new IconBadge(kind, 30, accent);
        top.add(badge);
        top.add(Box.createHorizontalStrut(9));
        JLabel name = Ui.label(title, 11, Font.PLAIN, Theme.SUBTEXT);
        name.setAlignmentY(Component.CENTER_ALIGNMENT);
        top.add(name);
        top.add(Box.createHorizontalGlue());
        if (index != null && !index.isEmpty()) {
            JLabel number = new JLabel(index);
            number.setFont(Theme.mono(10, false));
            number.setForeground(Theme.alpha(Theme.TEXT, 110));
            number.setAlignmentY(Component.CENTER_ALIGNMENT);
            top.add(number);
        }
        add(top, BorderLayout.NORTH);
        valueLabel.setFont(Theme.mono(26, false));

        valueLabel.setBorder(new EmptyBorder(8, 0, 2, 0));
        add(valueLabel, BorderLayout.CENTER);
        add(hintLabel, BorderLayout.SOUTH);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setHint(String hint) {
        hintLabel.setText(hint == null || hint.isEmpty() ? " " : hint);
    }
}
