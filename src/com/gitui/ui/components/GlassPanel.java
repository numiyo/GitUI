package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * 半透明圆角玻璃卡片。
 */
public class GlassPanel extends JPanel {

    private int radius = Theme.RADIUS;
    private int tint = 8;
    private boolean shadow = true;
    private Color borderColor = Theme.BORDER;

    public GlassPanel() {
        this(new BorderLayout());
    }

    public GlassPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(18, 20, 18, 20));
    }

    public GlassPanel radius(int radius) {
        this.radius = radius;
        return this;
    }

    public GlassPanel tint(int tint) {
        this.tint = tint;
        return this;
    }

    public GlassPanel shadow(boolean shadow) {
        this.shadow = shadow;
        return this;
    }

    public GlassPanel borderColor(Color color) {
        this.borderColor = color;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int r = Math.min(radius, Math.min(w, h));

        if (shadow) {
            for (int i = 9; i >= 1; i--) {
                int alpha = i > 5 ? 2 : 4;
                g2.setColor(new Color(0, 0, 0, alpha));
                g2.fillRoundRect(i, i + 3, w - i * 2, h - i * 2, r + i * 2, r + i * 2);
            }
            g2.setColor(new Color(0, 0, 0, 22));
            g2.fillRoundRect(1, 3, w - 3, h - 3, r + 2, r + 2);
        }

        // 亚克力底：先铺一层半透明深色，再叠白色高光，画面才有"板子"的厚度
        Color surface = Theme.themeIndex == 1 ? new Color(0x0A, 0x10, 0x18, 212)
                : Theme.themeIndex == 2 ? new Color(0xFF, 0xFF, 0xFF, 195)
                : new Color(0xF7, 0xFC, 0xF8, 168);
        g2.setColor(surface);
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        Color top = Theme.themeIndex == 1 ? new Color(255, 255, 255, Math.min(255, tint + 10))
                : new Color(Theme.ACCENT.getRed(), Theme.ACCENT.getGreen(), Theme.ACCENT.getBlue(), 13);
        Color bottom = Theme.themeIndex == 1 ? new Color(255, 255, 255, Math.max(4, tint - 4))
                : new Color(255, 255, 255, 18);
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        // 底部内阴影，模拟板材接缝
        int innerShade = Theme.themeIndex == 1 ? 40 : 15;
        g2.setPaint(new GradientPaint(0, h - 26, new Color(0, 0, 0, 0), 0, h - 1, new Color(0, 0, 0, innerShade)));
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, r, r);

        g2.setColor(Theme.alpha(Theme.ACCENT, Math.min(50, tint + 16)));
        g2.drawLine(r / 2, 1, w - r / 2, 1);

        g2.dispose();
        super.paintComponent(g);
    }
}
