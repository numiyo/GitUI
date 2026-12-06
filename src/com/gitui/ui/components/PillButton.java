package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JButton;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * 胶囊按钮：主按钮 / 柔和 / 幽灵 / 危险。
 */
public class PillButton extends JButton {

    public enum Style { PRIMARY, SOFT, GHOST, DANGER, DANGER_SOLID }

    private final Style style;
    private int radius = 9;
    private float hoverMix;
    private float pressMix;
    private Timer motion;

    public PillButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(Theme.font(13));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(8, 16, 8, 16));
        setIconTextGap(7);
        applyForeground();
        getModel().addChangeListener(e -> animateState());
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    public PillButton(String text, VectorIcons.Kind icon, Style style) {
        this(text, style);
        setIcon(VectorIcons.icon(icon, 15, foregroundFor(style)));
    }

    public PillButton radius(int radius) {
        this.radius = radius;
        return this;
    }

    @Override
    public void updateUI() {
        super.updateUI();
        // 父类构造时会回调 updateUI，此时 style 尚未赋值，需容错。
        if (style != null) {
            applyForeground();
        }
    }

    private void applyForeground() {
        setForeground(foregroundFor(style));
    }

    private void animateState() {
        if (motion == null) {
            motion = new Timer(15, e -> {
                float targetHover = getModel().isRollover() && isEnabled() ? 1f : 0f;
                float targetPress = getModel().isPressed() && isEnabled() ? 1f : 0f;
                hoverMix += (targetHover - hoverMix) * 0.34f;
                pressMix += (targetPress - pressMix) * 0.42f;
                if (Math.abs(targetHover - hoverMix) < 0.025f) hoverMix = targetHover;
                if (Math.abs(targetPress - pressMix) < 0.025f) pressMix = targetPress;
                repaint();
                if (hoverMix == targetHover && pressMix == targetPress) motion.stop();
            });
        }
        if (!motion.isRunning()) motion.start();
    }

    private static Color foregroundFor(Style style) {
        if (style == null) {
            return Theme.TEXT;
        }
        switch (style) {
            case PRIMARY:
            case DANGER_SOLID:
                return Color.WHITE;
            case DANGER:
                return new Color(0xFF, 0xA3, 0xB0);
            default:
                return Theme.TEXT;
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(34, d.height));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int r = Math.min(radius, h);
        boolean enabled = isEnabled();
        boolean hover = getModel().isRollover() && enabled;
        boolean press = getModel().isPressed() && enabled;
        int lift = Math.round(2 * hoverMix - 2 * pressMix);
        int top = -lift;

        Color fill;
        Color border = null;
        switch (style) {
            case PRIMARY: {
                Color topColor = Theme.mix(Theme.ACCENT, Theme.TEXT, 0.20f * hoverMix);
                Color bottom = Theme.mix(Theme.ACCENT_DEEP, Theme.derive(Theme.ACCENT_DEEP, 0.76f), pressMix);
                if (!enabled) {
                    topColor = new Color(0x3A, 0x44, 0x3D);
                    bottom = new Color(0x2A, 0x32, 0x2C);
                }
                fill = null;
                g2.setColor(new Color(0, 0, 0, 25 + Math.round(25 * hoverMix)));
                g2.fillRoundRect(0, 3, w, h - 2, r, r);
                g2.setPaint(new GradientPaint(0, top, topColor, 0, h + top, bottom));
                g2.fillRoundRect(0, top, w, h - 2, r, r);
                g2.setColor(new Color(255, 255, 255, 28 + Math.round(34 * hoverMix)));
                g2.drawLine(r / 2, top + 1, w - r / 2, top + 1);
                break;
            }
            case DANGER_SOLID: {
                Color topColor = hover ? new Color(0xFF, 0x8A, 0x9C) : new Color(0xF2, 0x5D, 0x74);
                Color bottom = press ? new Color(0xB3, 0x2D, 0x42) : new Color(0xD6, 0x3C, 0x55);
                if (!enabled) {
                    topColor = new Color(0x4A, 0x33, 0x3A);
                    bottom = new Color(0x36, 0x26, 0x2C);
                }
                g2.setPaint(new GradientPaint(0, top, topColor, 0, h + top, bottom));
                g2.fillRoundRect(0, top, w, h - 2, r, r);
                break;
            }
            case SOFT:
                fill = new Color(Theme.ACCENT.getRed(), Theme.ACCENT.getGreen(), Theme.ACCENT.getBlue(),
                        40 + Math.round(32 * hoverMix));
                if (!enabled) {
                    fill = new Color(255, 255, 255, 16);
                }
                border = Theme.alpha(Theme.ACCENT, enabled ? 120 : 40);
                g2.setColor(fill);
                g2.fillRoundRect(0, top, w, h - 1, r, r);
                break;
            case DANGER:
                fill = new Color(0xFF, 0x6B, 0x81, hover ? 54 : 30);
                border = new Color(0xFF, 0x6B, 0x81, enabled ? 120 : 40);
                g2.setColor(fill);
                g2.fillRoundRect(0, top, w, h - 1, r, r);
                break;
            default:
                g2.setColor(new Color(255, 255, 255, 14 + Math.round(22 * hoverMix)));
                g2.fillRoundRect(0, top, w, h - 1, r, r);
                border = new Color(255, 255, 255, 34 + Math.round(34 * hoverMix));
                break;
        }

        if (border != null) {
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, top, w - 1, h - 1, r, r);
        }
        if (hasFocus() && enabled) {
            g2.setColor(Theme.alpha(Theme.ACCENT, 190));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(2, 2 + top, w - 5, h - 6, Math.max(2, r - 2), Math.max(2, r - 2));
        }
        g2.dispose();

        if (!enabled) {
            g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color old = getForeground();
            setForeground(new Color(0x8A, 0x95, 0xAD));
            super.paintComponent(g2);
            setForeground(old);
            g2.dispose();
        } else {
            super.paintComponent(g);
        }
    }

    @Override
    protected void paintBorder(Graphics g) {
    }
}
