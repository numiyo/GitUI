package com.gitui.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 全局视觉主题：颜色、字体与强调色。
 */
public final class Theme {

    public static final int RADIUS = 18;

    public static final Color TEXT = new Color(0xF1, 0xF3, 0xEC);
    // Supporting copy remains readable over both the dark glass panels and the background.
    public static final Color SUBTEXT = new Color(0xC0, 0xCC, 0xC2);
    public static final Color MUTED = new Color(0xA0, 0xAF, 0xA5);
    public static final Color DANGER = new Color(0xD8, 0x8A, 0x82);
    public static final Color SUCCESS = new Color(0x8F, 0xBE, 0x9C);
    public static final Color WARNING = new Color(0xD2, 0xB5, 0x7C);
    public static final Color INFO = new Color(0x93, 0xB2, 0xAE);

    public static final Color GLASS = new Color(255, 255, 255, 10);
    public static final Color GLASS_STRONG = new Color(255, 255, 255, 18);
    public static final Color BORDER = new Color(255, 255, 255, 20);
    public static final Color BORDER_STRONG = new Color(255, 255, 255, 40);

    public static final Color[] ACCENTS = {
            new Color(0xB4, 0xD7, 0xBE),
            new Color(0x8F, 0xAF, 0xA8),
            new Color(0xC7, 0xB0, 0x84)
    };
    public static final String[] ACCENT_NAMES = {"若叶", "雾青", "砂金"};

    public static Color ACCENT = ACCENTS[0];
    public static Color ACCENT_DEEP = derive(ACCENT, 0.72f);
    public static int accentIndex = 0;

    public static final Color PANEL_DARK = new Color(0x0A, 0x11, 0x0D);
    public static final Color PANEL_DARK_2 = new Color(0x10, 0x1A, 0x13);

    public static final Font FONT;
    public static final Font SERIF;

    private static String pickSerif() {
        String[] prefer = {"Source Han Serif SC", "Noto Serif SC", "Songti SC", "SimSun", "Serif"};
        Set<String> available = new HashSet<String>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : prefer) {
            if (available.contains(name)) {
                return name;
            }
        }
        return "Serif";
    }

    /** 等宽字体：数字、编号、坐标这类"仪表读数"用，参考《明日方舟》的数字排版。 */
    public static Font mono(int size, boolean bold) {
        String[] prefer = {"Cascadia Mono", "Consolas", "JetBrains Mono", "DejaVu Sans Mono", "Monospaced"};
        Set<String> available = new HashSet<String>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String pick = "Monospaced";
        for (String name : prefer) {
            if (available.contains(name)) {
                pick = name;
                break;
            }
        }
        return new Font(pick, bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Font serif(int size, boolean bold) {
        return SERIF.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size);
    }

    static {
        String[] prefer = {
                "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC",
                "Noto Sans CJK SC", "Source Han Sans SC", "SansSerif"
        };
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        String pick = "SansSerif";
        for (String name : prefer) {
            if (available.contains(name)) {
                pick = name;
                break;
            }
        }
        FONT = new Font(pick, Font.PLAIN, 12);
        SERIF = new Font(pickSerif(), Font.PLAIN, 13);
    }

    private Theme() {
    }

    public static Font font(int size) {
        return FONT.deriveFont((float) size);
    }

    public static Font bold(int size) {
        return FONT.deriveFont(Font.BOLD, (float) size);
    }

    public static void setAccent(int index) {
        if (index < 0 || index >= ACCENTS.length) {
            index = 0;
        }
        accentIndex = index;
        ACCENT = ACCENTS[index];
        ACCENT_DEEP = derive(ACCENT, 0.66f);
    }

    public static java.awt.Font heading(int size) {
        return serif(size, true);
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                Math.max(0, Math.min(255, alpha)));
    }

    public static Color derive(Color color, float factor) {
        int r = Math.max(0, Math.min(255, Math.round(color.getRed() * factor)));
        int g = Math.max(0, Math.min(255, Math.round(color.getGreen() * factor)));
        int b = Math.max(0, Math.min(255, Math.round(color.getBlue() * factor)));
        return new Color(r, g, b);
    }

    public static Color mix(Color a, Color b, float ratio) {
        float r = 1f - ratio;
        return new Color(
                Math.round(a.getRed() * r + b.getRed() * ratio),
                Math.round(a.getGreen() * r + b.getGreen() * ratio),
                Math.round(a.getBlue() * r + b.getBlue() * ratio));
    }
}
