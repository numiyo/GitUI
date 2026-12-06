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

/** A small original vector cat mascot for the dashboard. */
public final class SakuraMascot extends JComponent {

    private Timer blinkTimer;
    private Timer reopenTimer;
    private boolean blinking;

    public SakuraMascot(int size) {
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
        setOpaque(false);
        setToolTipText("小猫 · 陪你整理每一次提交");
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

        // Cat ears and soft sage head.
        g.setColor(new Color(0x55, 0x78, 0x68));
        Path2D ears = new Path2D.Float();
        ears.moveTo(15, 27); ears.lineTo(13, 12); ears.lineTo(27, 20);
        ears.lineTo(37, 20); ears.lineTo(51, 12); ears.lineTo(49, 29);
        ears.closePath();
        g.fill(ears);
        g.setColor(new Color(0xD9, 0x9C, 0xA2, 180));
        Path2D innerEars = new Path2D.Float();
        innerEars.moveTo(18, 21); innerEars.lineTo(17, 16); innerEars.lineTo(24, 21); innerEars.closePath();
        innerEars.moveTo(40, 21); innerEars.lineTo(47, 16); innerEars.lineTo(46, 21); innerEars.closePath();
        g.fill(innerEars);
        g.setPaint(new GradientPaint(16, 21, new Color(0x72, 0x98, 0x7E),
                48, 50, new Color(0x4E, 0x74, 0x60)));
        g.fillOval(13, 18, 38, 36);

        // Face, eyes, nose and whiskers.
        g.setColor(new Color(0xF4, 0xE8, 0xD7));
        g.fillOval(19, 26, 26, 23);
        g.setColor(new Color(0x34, 0x50, 0x42));
        if (blinking) {
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(23, 32, 6, 3, 195, 150);
            g.drawArc(35, 32, 6, 3, 195, 150);
        } else {
            g.fillOval(25, 31, 3, 5);
            g.fillOval(36, 31, 3, 5);
        }
        g.setColor(new Color(0xD9, 0x9C, 0xA2, 150));
        g.fillOval(19, 36, 7, 3);
        g.fillOval(38, 36, 7, 3);
        g.setColor(new Color(0xA9, 0x71, 0x71));
        Path2D nose = new Path2D.Float();
        nose.moveTo(30, 36); nose.lineTo(34, 36); nose.lineTo(32, 39); nose.closePath();
        g.fill(nose);
        g.drawArc(28, 38, 5, 4, 200, 140);
        g.drawArc(32, 38, 5, 4, 200, 140);
        g.setColor(new Color(0xF4, 0xE8, 0xD7, 190));
        g.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(21, 37, 14, 35); g.drawLine(21, 40, 14, 41);
        g.drawLine(43, 37, 50, 35); g.drawLine(43, 40, 50, 41);
        // Small sakura collar charm.
        g.setColor(new Color(0xE7, 0xB8, 0xC4));
        g.fillOval(30, 48, 5, 5);
        g.setColor(new Color(0xF3, 0xDF, 0xA8));
        g.fillOval(31, 49, 3, 3);
        g.dispose();
    }
}
