package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Small status indicator; animates only while background work is active. */
public final class TaskSpinner extends JComponent {
    private Timer timer;
    private double angle;

    public TaskSpinner() {
        setPreferredSize(new Dimension(16, 16));
        setMinimumSize(new Dimension(16, 16));
        setMaximumSize(new Dimension(16, 16));
        setVisible(false);
    }

    public void setRunning(boolean running) {
        setVisible(running);
        if (running && timer == null) {
            timer = new Timer(45, e -> { angle += Math.PI / 16; repaint(); });
            timer.start();
        } else if (!running && timer != null) {
            timer.stop();
            timer = null;
            angle = 0;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.rotate(angle, getWidth() / 2.0, getHeight() / 2.0);
        VectorIcons.paint(g, VectorIcons.Kind.REFRESH, 1, 1, 14, Theme.ACCENT);
        g.dispose();
    }
}
