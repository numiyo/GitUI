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

    // Palette: 月白 / 墨黑 / 若叶青.
    public static Color TEXT = new Color(0xF1, 0xF2, 0xE9);
    // Supporting copy remains readable over both the dark glass panels and the background.
    public static Color SUBTEXT = new Color(0xC3, 0xCC, 0xC1);
    public static Color MUTED = new Color(0x9D, 0xAB, 0xA0);
    public static Color DANGER = new Color(0xD8, 0x8A, 0x82);
    public static Color SUCCESS = new Color(0x8F, 0xBE, 0x9C);
    public static Color WARNING = new Color(0xD2, 0xB5, 0x7C);
    public static Color INFO = new Color(0x93, 0xB2, 0xAE);

    public static final Color GLASS = new Color(255, 255, 255, 10);
    public static final Color GLASS_STRONG = new Color(255, 255, 255, 18);
    public static final Color BORDER = new Color(255, 255, 255, 20);
    public static final Color BORDER_STRONG = new Color(255, 255, 255, 40);

    public static final Color[] ACCENTS = {
            new Color(0xA9, 0xD7, 0xB5),
            new Color(0x8F, 0xAF, 0xA8),
            new Color(0xC7, 0xB0, 0x84)
    };
    public static final String[] ACCENT_NAMES = {"若叶", "雾青", "砂金"};

    public static Color ACCENT = ACCENTS[0];
    public static Color ACCENT_DEEP = derive(ACCENT, 0.72f);
    public static int accentIndex = 0;

    public static Color PANEL_DARK = new Color(0x0A, 0x10, 0x0D);
    public static Color PANEL_DARK_2 = new Color(0x12, 0x1A, 0x15);
    public static int themeIndex = 0;
    public static float fontScale = 1f;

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
        return FONT.deriveFont((float) size * fontScale);
    }

    public static Font bold(int size) {
        return FONT.deriveFont(Font.BOLD, (float) size * fontScale);
    }

    public static void setAccent(int index) {
        if (index < 0 || index >= ACCENTS.length) {
            index = 0;
        }
        accentIndex = index;
        ACCENT = ACCENTS[index];
        ACCENT_DEEP = derive(ACCENT, 0.66f);
    }

    public static void setTheme(int index) {
        themeIndex = Math.max(0, Math.min(2, index));
        if (themeIndex == 0) { // 若叶青：青绿到淡黄
            TEXT = new Color(0x25, 0x34, 0x2C);
            SUBTEXT = new Color(0x45, 0x5C, 0x4F);
            MUTED = new Color(0x5C, 0x70, 0x62);
            ACCENT = new Color(0x4E, 0x9B, 0x70);
            PANEL_DARK = new Color(0xD1, 0xE9, 0xDE);
            PANEL_DARK_2 = new Color(0xF0, 0xE7, 0xC7);
        } else if (themeIndex == 1) { // 炫酷黑
            TEXT = new Color(0xF0, 0xF5, 0xF4);
            SUBTEXT = new Color(0xC1, 0xD0, 0xCF);
            MUTED = new Color(0x92, 0xA6, 0xA4);
            ACCENT = new Color(0x67, 0xE0, 0xBE);
            PANEL_DARK = new Color(0x08, 0x0C, 0x13);
            PANEL_DARK_2 = new Color(0x14, 0x1D, 0x2A);
        } else { // 冷静白
            TEXT = new Color(0x28, 0x31, 0x2D);
            SUBTEXT = new Color(0x4E, 0x5C, 0x55);
            MUTED = new Color(0x62, 0x70, 0x68);
            ACCENT = new Color(0x3C, 0x83, 0x61);
            PANEL_DARK = new Color(0xE9, 0xEF, 0xEB);
            PANEL_DARK_2 = new Color(0xF8, 0xFA, 0xF8);
        }
        ACCENT_DEEP = derive(ACCENT, themeIndex == 1 ? 0.57f : 0.78f);
    }

    public static void setFontScale(float scale) {
        fontScale = Math.max(0.85f, Math.min(1.30f, scale));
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
