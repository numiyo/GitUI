package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 无边框窗口右上角的最小化 / 最大化 / 关闭按钮。
 */
public class WindowButton extends JButton {

    private VectorIcons.Kind kind;
    private final boolean danger;

    public WindowButton(VectorIcons.Kind kind, boolean danger) {
        this.kind = kind;
        this.danger = danger;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(42, 32));
        updateTooltip();
    }

    public void setKind(VectorIcons.Kind kind) {
        this.kind = kind;
        updateTooltip();
        repaint();
    }

    private void updateTooltip() {
        setToolTipText(kind == VectorIcons.Kind.CLOSE ? "关闭"
                : kind == VectorIcons.Kind.MINIMIZE ? "最小化"
                : kind == VectorIcons.Kind.RESTORE ? "还原" : "最大化");
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        boolean hover = getModel().isRollover();
        if (hover) {
            g2.setColor(danger ? new Color(0xE8, 0x3B, 0x52)
                    : Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 52 : 30));
            g2.fillRoundRect(2, 3, w - 4, h - 6, 8, 8);
        }
        Color color = hover && danger ? Color.WHITE : Theme.TEXT;
        VectorIcons.paint(g2, kind, w / 2 - 7, h / 2 - 7, 14, color);
        g2.dispose();
    }
}
