package com.gitui.ui.components;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

/** A small original vector mascot that gives the quiet terminal theme a gentle anime accent. */
public final class SakuraMascot extends JComponent {

    private Timer blinkTimer;
    private Timer reopenTimer;
    private boolean blinking;

    public SakuraMascot(int size) {
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
        setOpaque(false);
        setToolTipText("樱灵 · 陪你整理每一次提交");
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (blinkTimer == null) {
            blinkTimer = new Timer(3600, e -> {
                blinking = true;
                repaint();
                reopenTimer = new Timer(140, event -> {
                    blinking = false;
                    repaint();
                    if (blinkTimer == null) return;
                    blinkTimer.setInitialDelay(3900);
                    blinkTimer.restart();
                });
                reopenTimer.setRepeats(false);
                reopenTimer.start();
                blinkTimer.stop();
            });
            blinkTimer.setRepeats(false);
            blinkTimer.start();
        }
    }

    @Override
    public void removeNotify() {
        if (blinkTimer != null) {
            blinkTimer.stop();
            blinkTimer = null;
        }
        if (reopenTimer != null) {
            reopenTimer.stop();
            reopenTimer = null;
        }
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float s = Math.min(getWidth(), getHeight()) / 64f;
        g.scale(s, s);

        g.setColor(new Color(0xB8, 0xD7, 0xC2, 34));
        g.fillOval(4, 4, 56, 56);
        g.setColor(new Color(0xB8, 0xD7, 0xC2, 72));
        g.setStroke(new BasicStroke(1f));
        g.drawOval(4, 4, 56, 56);

        // Hair silhouette and twin locks.
        g.setColor(new Color(0x55, 0x78, 0x68));
        Path2D hair = new Path2D.Float();
        hair.moveTo(12, 31); hair.curveTo(10, 15, 22, 9, 32, 10);
        hair.curveTo(46, 9, 55, 18, 52, 34); hair.lineTo(49, 49);
        hair.curveTo(45, 47, 44, 40, 43, 34); hair.curveTo(36, 39, 25, 38, 19, 33);
        hair.lineTo(16, 49); hair.curveTo(12, 43, 11, 37, 12, 31); hair.closePath();
        g.fill(hair);
        g.setColor(new Color(0x73, 0x9B, 0x83));
        g.fillRoundRect(10, 30, 8, 19, 7, 7);
        g.fillRoundRect(46, 30, 8, 19, 7, 7);

        // Face.
        g.setPaint(new GradientPaint(18, 22, new Color(0xF6, 0xE8, 0xD9),
                45, 46, new Color(0xE8, 0xD2, 0xC7)));
        g.fillOval(17, 17, 30, 34);
        g.setColor(new Color(0x3B, 0x54, 0x48));
        if (blinking) {
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(23, 32, 5, 3, 195, 150);
            g.drawArc(36, 32, 5, 3, 195, 150);
        } else {
            g.fillOval(24, 31, 3, 5);
            g.fillOval(37, 31, 3, 5);
        }
        g.setColor(new Color(0xD9, 0x9C, 0xA2, 150));
        g.fillOval(20, 37, 7, 3);
        g.fillOval(37, 37, 7, 3);
        g.setColor(new Color(0xA9, 0x71, 0x71));
        g.drawArc(29, 37, 7, 5, 205, 130);

        // A tiny sakura hair pin.
        g.setColor(new Color(0xE7, 0xB8, 0xC4));
        g.fillOval(42, 18, 5, 5);
        g.fillOval(46, 21, 5, 5);
        g.fillOval(42, 24, 5, 5);
        g.fillOval(38, 21, 5, 5);
        g.setColor(new Color(0xF3, 0xDF, 0xA8));
        g.fillOval(43, 22, 3, 3);
        g.dispose();
    }
}
