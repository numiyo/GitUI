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
            for (int i = 5; i >= 1; i--) {
                g2.setColor(new Color(0, 0, 0, 5));
                g2.fillRoundRect(i, i + 2, w - i * 2, h - i * 2, r + i * 2, r + i * 2);
            }
        }

        // 亚克力底：先铺一层半透明深色，再叠白色高光，画面才有"板子"的厚度
        g2.setColor(new Color(0x0A, 0x11, 0x0D, 118));
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        Color top = new Color(255, 255, 255, Math.min(255, tint + 10));
        Color bottom = new Color(255, 255, 255, Math.max(4, tint - 4));
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        // 底部内阴影，模拟板材接缝
        g2.setPaint(new GradientPaint(0, h - 26, new Color(0, 0, 0, 0), 0, h - 1, new Color(0, 0, 0, 40)));
        g2.fillRoundRect(0, 0, w - 1, h - 1, r, r);

        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, r, r);

        g2.setColor(new Color(255, 255, 255, Math.min(86, tint + 34)));
        g2.drawLine(r / 2, 1, w - r / 2, 1);

        g2.dispose();
        super.paintComponent(g);
    }
}
