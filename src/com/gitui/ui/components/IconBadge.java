package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 圆形图标徽章。
 */
public class IconBadge extends JComponent {

    private final VectorIcons.Kind kind;
    private final int size;
    private Color accent;

    public IconBadge(VectorIcons.Kind kind, int size) {
        this(kind, size, Theme.ACCENT);
    }

    public IconBadge(VectorIcons.Kind kind, int size, Color accent) {
        this.kind = kind;
        this.size = size;
        this.accent = accent;
        setPreferredSize(new java.awt.Dimension(size, size));
        setMinimumSize(new java.awt.Dimension(size, size));
        setMaximumSize(new java.awt.Dimension(size, size));
        setOpaque(false);
    }

    public void setAccent(Color accent) {
        this.accent = accent;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(size, Math.min(getWidth(), getHeight()));
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 38));
        g2.fillOval(0, 0, s, s);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 90));
        g2.setStroke(new BasicStroke(1f));
        g2.drawOval(0, 0, s - 1, s - 1);
        int iconSize = Math.round(s * 0.48f);
        VectorIcons.paint(g2, kind, (s - iconSize) / 2, (s - iconSize) / 2, iconSize, accent);
        g2.dispose();
    }
}
