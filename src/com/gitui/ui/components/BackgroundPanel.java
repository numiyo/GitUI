package com.gitui.ui.components;

import com.gitui.ui.Theme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * 暮色天空背景：由深到浅的黄昏渐变、地平线微光、稀疏星点与细颗粒。
 * 插画仅作为极低透明度的底纹，避免抢走文字。动画只有一层缓慢漂移的光。
 */
public class BackgroundPanel extends JPanel {

    private static final BufferedImage ART = loadArt();

    private static BufferedImage loadArt() {
        try {
            java.io.File file = new java.io.File("assets/ui-bg.png");
            if (file.isFile()) {
                return javax.imageio.ImageIO.read(file);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private BufferedImage cache;
    private int cacheW;
    private int cacheH;
    private int cacheAccent;
    private int cacheTheme = -1;
    private Timer breathe;
    private float phase;

    public BackgroundPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (breathe == null) {
            breathe = new Timer(120, e -> {
                phase += 0.008f;
                if (phase > (float) (Math.PI * 2)) {
                    phase = 0f;
                }
                repaint();
            });
            breathe.start();
        }
    }

    @Override
    public void removeNotify() {
        if (breathe != null) {
            breathe.stop();
            breathe = null;
        }
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int accent = Theme.ACCENT.getRGB();
        if (cache == null || cacheW != w || cacheH != h || cacheAccent != accent || cacheTheme != Theme.themeIndex) {
            cache = build(w, h);
            cacheW = w;
            cacheH = h;
            cacheAccent = accent;
            cacheTheme = Theme.themeIndex;
        }
        g.drawImage(cache, 0, 0, null);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int moonX = (int) (w * 0.88f);
        int moonY = (int) (h * 0.16f);
        int moonSize = Math.max(30, Math.min(56, w / 25));
        g2.setPaint(new RadialGradientPaint(new Point(moonX, moonY), moonSize * 2.1f,
                new float[]{0f, 0.48f, 1f},
                new Color[]{new Color(0xD8, 0xE8, 0xD4, 18), new Color(0xB8, 0xD1, 0xBD, 7),
                        new Color(0, 0, 0, 0)}, MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g2.fillOval(moonX - moonSize * 2, moonY - moonSize * 2, moonSize * 4, moonSize * 4);
        g2.setColor(new Color(0xD7, 0xE4, 0xCE, Theme.themeIndex == 1 ? 44 : 24));
        g2.fillOval(moonX - moonSize / 2, moonY - moonSize / 2, moonSize, moonSize);
        g2.setColor(Theme.themeIndex == 1 ? new Color(0x0C, 0x14, 0x0F, 176)
                : new Color(0xD1, 0xE9, 0xDE, 105));
        g2.fillOval(moonX - moonSize / 5, moonY - moonSize * 3 / 5, moonSize, moonSize);

        // A slender sakura branch frames the right edge without crossing the content area.
        g2.setColor(new Color(0xAA, 0x91, 0x87, 16));
        g2.setStroke(new java.awt.BasicStroke(1.4f, java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND));
        java.awt.geom.Path2D branch = new java.awt.geom.Path2D.Float();
        branch.moveTo(w * 1.02, h * 0.42);
        branch.curveTo(w * 0.96, h * 0.36, w * 0.92, h * 0.25, w * 0.90, h * 0.08);
        branch.moveTo(w * 0.96, h * 0.34);
        branch.curveTo(w * 0.90, h * 0.32, w * 0.87, h * 0.29, w * 0.84, h * 0.24);
        branch.moveTo(w * 0.93, h * 0.25);
        branch.curveTo(w * 0.88, h * 0.23, w * 0.86, h * 0.19, w * 0.85, h * 0.14);
        g2.draw(branch);
        // 地平线微光的缓慢呼吸
        int alpha = (int) Math.max(0, 10f + 5f * (float) Math.sin(phase));
        if (alpha > 0) {
            g2.setPaint(new RadialGradientPaint(
                    new Point((int) (w * 0.58f), (int) (h * 0.62f)), Math.max(w, h) * 0.6f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{Theme.alpha(Theme.ACCENT, alpha), Theme.alpha(Theme.ACCENT, alpha / 3),
                            new Color(0, 0, 0, 0)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g2.fillRect(0, 0, w, h);
        }
        // A few sakura petals drift slowly through the backdrop as a quiet anime accent.
        g2.setColor(new Color(0xE7, 0xB8, 0xC4, 58));
        for (int i = 0; i < 7; i++) {
            double progress = (phase / (Math.PI * 2) + i * 0.173) % 1.0;
            int x = (int) ((i * 173 + progress * 90) % Math.max(1, w));
            int y = (int) (h * (0.16 + ((i * 0.137 + progress * 0.18) % 0.68)));
            Graphics2D petal = (Graphics2D) g2.create();
            petal.rotate(Math.sin(phase + i) * 0.5, x, y);
            petal.fillOval(x, y, 8, 5);
            petal.dispose();
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private BufferedImage build(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (Theme.themeIndex == 2) {
            g.setPaint(new GradientPaint(0, 0, new Color(0xF4, 0xF8, 0xF5),
                    w, h, new Color(0xE3, 0xEE, 0xE8)));
            g.fillRect(0, 0, w, h);
        } else if (Theme.themeIndex == 0) {
            g.setPaint(new GradientPaint(0, 0, new Color(0xA9, 0xD8, 0xC7),
                    w * 0.88f, h, new Color(0xE9, 0xDD, 0xB2)));
            g.fillRect(0, 0, w, h);
        } else {
        // 炫酷黑：深墨蓝到石墨色
        float[] stops = {0f, 0.42f, 0.60f, 0.66f, 0.82f, 1f};
        Color[] colors = {
                new Color(0x06, 0x08, 0x0D), new Color(0x0B, 0x12, 0x1B),
                new Color(0x12, 0x1C, 0x29), new Color(0x10, 0x19, 0x25),
                new Color(0x0A, 0x10, 0x18), new Color(0x05, 0x08, 0x0D),
        };
        for (int y = 0; y < h; y++) {
            float t = y / (float) h;
            int i = 0;
            while (i < stops.length - 2 && t > stops[i + 1]) {
                i++;
            }
            float span = Math.max(0.0001f, stops[i + 1] - stops[i]);
            float k = Math.min(1f, Math.max(0f, (t - stops[i]) / span));
            int r = (int) (colors[i].getRed() + (colors[i + 1].getRed() - colors[i].getRed()) * k);
            int gg = (int) (colors[i].getGreen() + (colors[i + 1].getGreen() - colors[i].getGreen()) * k);
            int b = (int) (colors[i].getBlue() + (colors[i + 1].getBlue() - colors[i].getBlue()) * k);
            g.setColor(new Color(r, gg, b));
            g.drawLine(0, y, w, y);
        }
        }

        // 底纹：极低透明度插画，只提供颗粒与色温
        if (ART != null) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(Theme.themeIndex == 1 ? 0.14f : 0.055f));
            double scale = Math.max(w / (double) ART.getWidth(), h / (double) ART.getHeight());
            int dw = (int) (ART.getWidth() * scale) + 2;
            int dh = (int) (ART.getHeight() * scale) + 2;
            g.drawImage(ART, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
            g.setComposite(old);
        }

        // 地平线光带
        g.setPaint(new RadialGradientPaint(
                new Point((int) (w * 0.58f), (int) (h * 0.62f)), Math.max(w, h) * 0.52f,
                new float[]{0f, 1f},
                new Color[]{Theme.alpha(Theme.ACCENT, Theme.themeIndex == 1 ? 46 : 30), new Color(0, 0, 0, 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fillRect(0, 0, w, h);

        // 天地交界的一条极细亮线
        g.setPaint(new GradientPaint(0, (float) (h * 0.615f), new Color(255, 255, 255, 0),
                w * 0.5f, (float) (h * 0.615f), Theme.alpha(Theme.ACCENT, 38), true));
        g.drawLine(0, (int) (h * 0.615f), w, (int) (h * 0.615f));

        // 星点只出现在上半部
        Random random = new Random(20261226L);
        for (int i = 0; i < 180; i++) {
            int x = random.nextInt(w);
            int y = random.nextInt((int) Math.max(1, h * 0.55));
            int a = 8 + random.nextInt(38);
            g.setColor(Theme.themeIndex == 1 ? new Color(230, 240, 245, a)
                    : new Color(255, 255, 255, Math.min(30, a)));
            g.fillRect(x, y, 1, 1);
        }

        // 暗角
        if (Theme.themeIndex == 1) {
            g.setPaint(new RadialGradientPaint(new Point(w / 2, h / 2), Math.max(w, h) * 0.78f,
                    new float[]{0.35f, 1f},
                    new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 132)},
                    MultipleGradientPaint.CycleMethod.NO_CYCLE));
            g.fillRect(0, 0, w, h);
        }

        for (int i = 0; i < 700; i++) {
            int x = random.nextInt(w);
            int y = random.nextInt(h);
            int a = 2 + random.nextInt(7);
            g.setColor(new Color(255, 255, 255, a));
            g.fillRect(x, y, 1, 1);
        }
        g.dispose();
        return image;
    }
}
