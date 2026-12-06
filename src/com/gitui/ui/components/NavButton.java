package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 侧边栏导航按钮（图标 + 文字 + 选中高亮）。
 */
public class NavButton extends JToggleButton {

    private final String label;
    private final VectorIcons.Kind kind;

    public NavButton(String label, VectorIcons.Kind kind) {
        super(label);
        this.label = label;
        this.kind = kind;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(196, 44));
        setMaximumSize(new Dimension(196, 44));
        setMinimumSize(new Dimension(196, 44));
        setFont(Theme.font(13));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        boolean selected = isSelected();
        boolean enabled = isEnabled();
        boolean hover = getModel().isRollover() && enabled;

        if (selected) {
            g2.setColor(Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 42 : 34));
            g2.fillRoundRect(0, 2, w, h - 4, 12, 12);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(0, h / 2 - 9, 3, 18, 3, 3);
        } else if (hover) {
            g2.setColor(Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 22 : 16));
            g2.fillRoundRect(0, 2, w, h - 4, 12, 12);
        }

        Color color;
        if (!enabled) {
            color = Theme.MUTED;
        } else if (selected) {
            color = Theme.ACCENT;
        } else {
            color = hover ? Theme.TEXT : Theme.SUBTEXT;
        }

        VectorIcons.paint(g2, kind, 17, h / 2 - 9, 18, color);
        g2.setFont(selected ? Theme.bold(13) : Theme.font(13));
        g2.setColor(enabled ? (selected ? Theme.TEXT : color) : new Color(0x4B, 0x56, 0x70));
        FontMetrics fm = g2.getFontMetrics();
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(label, 47, textY);

        if (selected) {
            g2.setColor(Theme.alpha(Theme.ACCENT, 100));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 2, w - 1, h - 5, 12, 12);
        }
        g2.dispose();
    }

    public String labelText() {
        return label;
    }
}
