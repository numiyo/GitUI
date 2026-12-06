package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 小号状态徽章，例如「成功」「失败」「当前分支」。
 */
public class Badge extends JLabel {

    private Color tone = Theme.INFO;

    public Badge(String text, Color tone) {
        setOpaque(false);
        setFont(Theme.font(10).deriveFont(Font.BOLD));
        setBorder(new EmptyBorder(2, 8, 3, 8));
        set(text, tone);
    }

    public void set(String text, Color tone) {
        this.tone = tone == null ? Theme.INFO : tone;
        setText(text);
        setForeground(this.tone);
        setVisible(text != null && !text.isEmpty());
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 36));
        g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 92));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.dispose();
        super.paintComponent(g);
    }
}
