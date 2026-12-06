package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Flat, rounded scrollbar whose track and thumb follow the selected application theme. */
public final class ThemeScrollBarUI extends BasicScrollBarUI {

    public static javax.swing.plaf.ComponentUI createUI(JComponent component) {
        return new ThemeScrollBarUI();
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return zeroButton();
    }

    private JButton zeroButton() {
        JButton button = new JButton();
        button.setPreferredSize(new java.awt.Dimension(0, 0));
        button.setMinimumSize(new java.awt.Dimension(0, 0));
        button.setMaximumSize(new java.awt.Dimension(0, 0));
        button.setFocusable(false);
        return button;
    }

    @Override
    protected void configureScrollBarColors() {
        thumbColor = Theme.alpha(Theme.ACCENT, 185);
        thumbDarkShadowColor = Theme.alpha(Theme.ACCENT_DEEP, 180);
        thumbHighlightColor = Theme.mix(Theme.ACCENT, Color.WHITE, 0.22f);
        thumbLightShadowColor = Theme.alpha(Theme.ACCENT, 120);
        trackColor = Theme.themeIndex == 1 ? new Color(0x12, 0x18, 0x22) : Theme.alpha(Theme.ACCENT, 24);
        trackHighlightColor = trackColor;
    }

    @Override
    protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color track = Theme.themeIndex == 1 ? new Color(0x13, 0x1A, 0x24)
                : Theme.themeIndex == 2 ? new Color(0xE5, 0xEB, 0xE7)
                : new Color(0xD6, 0xE5, 0xDC);
        g.setColor(track);
        int arc = scrollbar.getOrientation() == JScrollBar.VERTICAL ? bounds.width : bounds.height;
        g.fillRoundRect(bounds.x + 2, bounds.y + 2, Math.max(0, bounds.width - 4),
                Math.max(0, bounds.height - 4), arc, arc);
        g.dispose();
    }

    @Override
    protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
        if (bounds.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color thumb = isDragging ? Theme.ACCENT_DEEP
                : isThumbRollover() ? Theme.mix(Theme.ACCENT, Color.WHITE, 0.12f) : Theme.ACCENT;
        g.setColor(thumb);
        int inset = 3;
        int arc = scrollbar.getOrientation() == JScrollBar.VERTICAL ? bounds.width : bounds.height;
        g.fillRoundRect(bounds.x + inset, bounds.y + inset, Math.max(1, bounds.width - inset * 2),
                Math.max(1, bounds.height - inset * 2), arc, arc);
        g.dispose();
    }
}
