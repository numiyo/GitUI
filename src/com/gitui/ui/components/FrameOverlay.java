package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 无边框窗口的玻璃遮罩层：负责 Toast 通知与边缘拖拽缩放。
 * contains() 仅命中窗口边缘，其余区域鼠标事件穿透到下层组件。
 */
public class FrameOverlay extends JComponent {

    public enum ToastType { SUCCESS, ERROR, INFO }

    private static final int EDGE = 5;
    private static final int TOAST_IN = 160;
    private static final int TOAST_HOLD = 2800;
    private static final int TOAST_OUT = 260;

    private final JFrame frame;

    private String toastText;
    private ToastType toastType = ToastType.INFO;
    private long toastStart;
    private float toastAlpha;
    private Rectangle toastRect;
    private Timer toastTimer;

    private int resizeDir;
    private Point dragStart;
    private Rectangle dragBounds;
    private boolean resizing;

    public FrameOverlay(JFrame frame) {
        this.frame = frame;
        setOpaque(false);
        setVisible(true);
        setFocusable(false);
        addMouseListener(new ResizeMouseHandler());
        addMouseMotionListener(new ResizeMouseHandler());
        setCursor(Cursor.getDefaultCursor());
    }

    public void toast(String message, ToastType type) {
        this.toastText = message;
        this.toastType = type;
        this.toastStart = System.currentTimeMillis();
        this.toastAlpha = 0f;
        if (toastTimer != null) {
            toastTimer.stop();
        }
        toastTimer = new Timer(16, e -> tickToast());
        toastTimer.start();
        repaintToastArea();
    }

    private void tickToast() {
        long elapsed = System.currentTimeMillis() - toastStart;
        int total = TOAST_IN + TOAST_HOLD + TOAST_OUT;
        if (elapsed >= total) {
            toastText = null;
            toastAlpha = 0f;
            toastTimer.stop();
            repaintToastArea();
            return;
        }
        if (elapsed < TOAST_IN) {
            toastAlpha = elapsed / (float) TOAST_IN;
        } else if (elapsed < TOAST_IN + TOAST_HOLD) {
            toastAlpha = 1f;
        } else {
            toastAlpha = 1f - (elapsed - TOAST_IN - TOAST_HOLD) / (float) TOAST_OUT;
        }
        repaintToastArea();
    }

    private void repaintToastArea() {
        if (toastRect != null) {
            repaint(toastRect.x - 20, toastRect.y - 20, toastRect.width + 40, toastRect.height + 40);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (toastText == null || toastAlpha <= 0.01f) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int maxTextWidth = Math.min(420, getWidth() - 140);
        g2.setFont(Theme.font(13));
        FontMetrics fm = g2.getFontMetrics();
        String text = toastText;
        if (fm.stringWidth(text) > maxTextWidth) {
            while (text.length() > 4 && fm.stringWidth(text + "...") > maxTextWidth) {
                text = text.substring(0, text.length() - 1);
            }
            text = text + "...";
        }
        int textWidth = fm.stringWidth(text);
        int width = textWidth + 78;
        int height = 48;
        int x = getWidth() - width - 26;
        int y = getHeight() - height - 22;
        toastRect = new Rectangle(x, y, width, height);

        Color accent = toastType == ToastType.SUCCESS ? Theme.SUCCESS
                : toastType == ToastType.ERROR ? Theme.DANGER : Theme.INFO;
        int alpha = (int) (255 * toastAlpha);

        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(toastAlpha));
        g2.setColor(new Color(0, 0, 0, 110));
        g2.fillRoundRect(x + 1, y + 4, width, height, 16, 16);
        g2.setColor(new Color(13, 20, 36, 244));
        g2.fillRoundRect(x, y, width, height, 16, 16);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 150));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, width - 1, height - 1, 16, 16);

        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 52));
        g2.fillOval(x + 14, y + height / 2 - 13, 26, 26);
        VectorIcons.Kind icon = toastType == ToastType.SUCCESS ? VectorIcons.Kind.CHECK
                : toastType == ToastType.ERROR ? VectorIcons.Kind.CLOSE : VectorIcons.Kind.INFO;
        VectorIcons.paint(g2, icon, x + 20, y + height / 2 - 7, 14, accent);
        g2.setColor(new Color(0xEC, 0xF2, 0xFF));
        g2.setFont(Theme.font(13));
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(text, x + 52, y + (height - fm2.getHeight()) / 2 + fm2.getAscent());
        g2.dispose();
    }

    @Override
    public boolean contains(int x, int y) {
        if (resizing) {
            return true;
        }
        return frame.isResizable() && !isMaximized() && edgeAt(x, y) != 0;
    }

    private boolean isMaximized() {
        int state = frame.getExtendedState();
        return (state & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
    }

    private int edgeAt(int x, int y) {
        int w = getWidth();
        int h = getHeight();
        int dir = 0;
        if (y <= EDGE) {
            dir |= 1;
        }
        if (y >= h - EDGE) {
            dir |= 2;
        }
        if (x <= EDGE) {
            dir |= 4;
        }
        if (x >= w - EDGE) {
            dir |= 8;
        }
        return dir;
    }

    private static Cursor cursorFor(int dir) {
        switch (dir) {
            case 1:
            case 2:
                return Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR);
            case 4:
            case 8:
                return Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR);
            case 5:
            case 10:
                return Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR);
            case 9:
            case 6:
                return Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR);
            default:
                return Cursor.getDefaultCursor();
        }
    }

    private final class ResizeMouseHandler extends MouseAdapter {
        @Override
        public void mouseMoved(MouseEvent e) {
            if (!frame.isResizable() || isMaximized()) {
                setCursor(Cursor.getDefaultCursor());
                return;
            }
            setCursor(cursorFor(edgeAt(e.getX(), e.getY())));
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (!resizing) {
                setCursor(Cursor.getDefaultCursor());
            }
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || isMaximized()) {
                return;
            }
            int dir = edgeAt(e.getX(), e.getY());
            if (dir == 0) {
                return;
            }
            resizeDir = dir;
            resizing = true;
            dragStart = e.getLocationOnScreen();
            dragBounds = frame.getBounds();
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (!resizing) {
                return;
            }
            Point now = e.getLocationOnScreen();
            int dx = now.x - dragStart.x;
            int dy = now.y - dragStart.y;
            Rectangle b = new Rectangle(dragBounds);
            Dimension min = frame.getMinimumSize();
            if ((resizeDir & 4) != 0) {
                int newW = b.width - dx;
                if (newW >= min.width) {
                    b.x += dx;
                    b.width = newW;
                }
            }
            if ((resizeDir & 8) != 0) {
                b.width = Math.max(min.width, b.width + dx);
            }
            if ((resizeDir & 1) != 0) {
                int newH = b.height - dy;
                if (newH >= min.height) {
                    b.y += dy;
                    b.height = newH;
                }
            }
            if ((resizeDir & 2) != 0) {
                b.height = Math.max(min.height, b.height + dy);
            }
            frame.setBounds(b);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            resizing = false;
            resizeDir = 0;
            setCursor(Cursor.getDefaultCursor());
        }
    }
}
