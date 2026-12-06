package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 应用 Logo：渐变圆角方块 + Git 分支图形。
 */
public class LogoMark extends JComponent {

    private final int size;

    public LogoMark(int size) {
        this.size = size;
        setPreferredSize(new java.awt.Dimension(size, size));
        setMinimumSize(new java.awt.Dimension(size, size));
        setMaximumSize(new java.awt.Dimension(size, size));
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(size, Math.min(getWidth(), getHeight()));
        float pad = s * 0.04f;
        RoundRectangle2D frame = new RoundRectangle2D.Float(pad, pad, s - pad * 2, s - pad * 2,
                s * 0.30f, s * 0.30f);
        g2.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.ACCENT, Color.WHITE, 0.25f),
                s, s, Theme.derive(Theme.ACCENT, 0.7f)));
        g2.fill(frame);
        g2.setColor(new Color(255, 255, 255, 60));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(frame);

        float scale = s / 24f;
        g2.scale(scale, scale);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Ellipse2D.Float(5.4f, 3.4f, 5.4f, 5.4f));
        g2.draw(new Ellipse2D.Float(5.4f, 15.2f, 5.4f, 5.4f));
        g2.draw(new Ellipse2D.Float(14.2f, 9.3f, 5.4f, 5.4f));
        g2.draw(new Line2D.Float(8.1f, 8.8f, 8.1f, 15.2f));
        g2.draw(new Path2D.Float() {{
            moveTo(8.1f, 11f);
            lineTo(8.1f, 11.6f);
            quadTo(8.1f, 12.2f, 9f, 12.2f);
            lineTo(14.2f, 12.2f);
        }});
        g2.dispose();
    }
}
