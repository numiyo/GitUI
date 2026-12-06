package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 首字母渐变头像。
 */
public class Avatar extends JComponent {

    private String name = "";
    private int size = 38;

    public Avatar(int size) {
        this.size = size;
        setPreferredSize(new java.awt.Dimension(size, size));
        setMinimumSize(new java.awt.Dimension(size, size));
        setMaximumSize(new java.awt.Dimension(size, size));
        setOpaque(false);
    }

    public void setName(String name) {
        this.name = name == null ? "" : name;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(size, Math.min(getWidth(), getHeight()));
        g2.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.ACCENT, Color.WHITE, 0.18f),
                s, s, Theme.derive(Theme.ACCENT, 0.7f)));
        g2.fillOval(0, 0, s, s);
        g2.setColor(new Color(255, 255, 255, 46));
        g2.drawOval(0, 0, s - 1, s - 1);

        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        g2.setFont(Theme.bold(Math.max(13, s / 2 - 1)));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        int x = (s - fm.stringWidth(initial)) / 2;
        int y = (s - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(initial, x, y);
        g2.dispose();
    }
}
