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
import java.awt.geom.RoundRectangle2D;

/**
 * 近七日提交活动柱状图。
 */
public class CommitChart extends JComponent {

    private int[] values = new int[0];
    private String[] labels = new String[0];

    public CommitChart() {
        setOpaque(false);
        setPreferredSize(new java.awt.Dimension(320, 168));
        setMinimumSize(new java.awt.Dimension(220, 130));
    }

    public void setData(int[] values, String[] labels) {
        this.values = values == null ? new int[0] : values;
        this.labels = labels == null ? new String[0] : labels;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int left = 6;
        int right = 6;
        int top = 18;
        int bottom = 22;
        int chartH = h - top - bottom;
        int n = values.length;

        g2.setColor(new Color(255, 255, 255, 12));
        g2.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= 3; i++) {
            int y = top + chartH * i / 3;
            g2.drawLine(left, y, w - right, y);
        }

        if (n == 0) {
            g2.dispose();
            return;
        }

        int max = 1;
        for (int value : values) {
            max = Math.max(max, value);
        }
        int slot = Math.max(1, (w - left - right) / n);
        int barW = Math.max(8, Math.min(26, (int) (slot * 0.42)));
        FontMetrics fm = g2.getFontMetrics(Theme.font(10));

        for (int i = 0; i < n; i++) {
            int cx = left + slot * i + slot / 2;
            int value = values[i];
            int barH = value <= 0 ? 3 : Math.max(6, Math.round(chartH * (value / (float) max)));
            int x = cx - barW / 2;
            int y = top + chartH - barH;

            g2.setPaint(new GradientPaint(0, y, Theme.mix(Theme.ACCENT, Color.WHITE, 0.18f),
                    0, top + chartH, Theme.derive(Theme.ACCENT, 0.55f)));
            g2.fill(new RoundRectangle2D.Float(x, y, barW, barH, barW, barW));
            g2.setColor(new Color(255, 255, 255, 46));
            g2.draw(new RoundRectangle2D.Float(x, y, barW, barH, barW, barW));

            if (value > 0) {
                g2.setFont(Theme.font(10));
                g2.setColor(Theme.SUBTEXT);
                String count = String.valueOf(value);
                g2.drawString(count, cx - fm.stringWidth(count) / 2, y - 5);
            }
            if (i < labels.length && labels[i] != null) {
                g2.setFont(Theme.font(10));
                g2.setColor(Theme.MUTED);
                int tw = fm.stringWidth(labels[i]);
                g2.drawString(labels[i], cx - tw / 2, h - 6);
            }
        }
        g2.dispose();
    }
}
