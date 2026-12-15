package net.kasax.questsicons.quest;

import java.util.List;

/**
 * The colours of the quest book screens. The original look is purple. Every other theme turns all of its colours around
 * the colour wheel by the same angle and keeps their lightness, so dark panels stay dark and text stays light: "blue",
 * "cyan", "green", "red", "orange" and "pink" are presets, "gray" takes the colour almost out, "custom" turns the
 * purple to a colour of your choice (its hue and saturation; its lightness is ignored so the book stays readable).
 * Pure colour maths without Minecraft classes, so the server can read and check a book's theme and tests can run it.
 */
public final class ThemePalette {
    public static final String PURPLE = "purple";
    public static final String CUSTOM = "custom";
    /** The presets in menu order, purple (the original look) first. */
    public static final List<String> PRESETS = List.of(PURPLE, "blue", "cyan", "green", "red", "orange", "pink", "gray");
    /** The main colour (borders) of the purple look; a custom colour is measured against it. */
    public static final int BASE_COLOR = 0x7E0CC9;

    // Indexes into a palette.
    public static final int BG_TOP = 0;
    public static final int BG_BOTTOM = 1;
    public static final int PANEL = 2;
    public static final int PANEL_LIGHT = 3;
    public static final int BORDER = 4;
    public static final int ACCENT = 5;
    public static final int TEXT = 6;
    public static final int MUTED = 7;
    public static final int LOCKED = 8;
    public static final int AVAILABLE = 9;
    public static final int BUTTON = 10;
    public static final int BUTTON_HOVER = 11;
    public static final int BUTTON_BORDER = 12;
    public static final int BUTTON_DISABLED_BORDER = 13;
    public static final int CELL = 14;
    public static final int CELL_BORDER = 15;
    public static final int POPUP = 16;
    public static final int CHAPTER_TEXT = 17;
    public static final int LINE_TEXT = 18;
    public static final int DEPENDENCY = 19;
    public static final int DIM = 20;
    public static final int TINT_SOFT = 21;
    public static final int TINT = 22;
    public static final int TINT_STRONG = 23;
    public static final int SCROLLBAR = 24;
    public static final int SIZE = 25;

    /** The purple look, ARGB, in index order (the colours Quest Icons always had). */
    private static final int[] PURPLE_PALETTE = {
            0xF0120A1E, 0xF00A0612, 0xF0160E24, 0xF0221636,     // backgrounds, panels
            0xFF7E0CC9, 0xFFC084FC, 0xFFF3E8FF, 0xFF9C8DB0,     // border, accent, text, muted
            0xFF5A5468, 0xFFE7D4FF,                             // locked, available
            0xFF261839, 0xFF3A2358, 0xFF5B3A86, 0xFF3A2C4C,     // button, hovered, border, disabled border
            0xFF1C1230, 0xFF3A2858, 0xF8140C22,                 // picker cell, cell border, popup menu
            0xFFD6C8EA, 0xFFE6DCF5, 0xFF4A4458, 0xFF8A8494,     // chapter names, panel lines, open dependency, dim badge
            0x407E0CC9, 0x607E0CC9, 0x807E0CC9, 0xA0C084FC};    // tints of the border colour, scroll bar

    private static final float BASE_HUE = hsl(BASE_COLOR)[0];
    private static final float BASE_SAT = hsl(BASE_COLOR)[1];

    private ThemePalette() {
    }

    /** Whether the name is a preset or "custom". */
    public static boolean isKnown(String theme) {
        return theme.equals(CUSTOM) || PRESETS.contains(theme);
    }

    /** The palette of a theme (a copy); unknown names give purple. {@code customColor} (RGB) only counts for "custom". */
    public static int[] of(String theme, int customColor) {
        switch (theme) {
            case "blue": return turned(218f - BASE_HUE, 1f);
            case "cyan": return turned(186f - BASE_HUE, 1f);
            case "green": return turned(138f - BASE_HUE, 0.9f);
            case "red": return turned(356f - BASE_HUE, 1f);
            case "orange": return turned(26f - BASE_HUE, 1f);
            case "pink": return turned(322f - BASE_HUE, 1f);
            case "gray": return turned(220f - BASE_HUE, 0.12f);
            case CUSTOM: {
                int rgb = customColor & 0xFFFFFF;
                if (rgb == BASE_COLOR) break;
                float[] c = hsl(rgb);
                return turned(c[0] - BASE_HUE, BASE_SAT <= 0f ? 1f : c[1] / BASE_SAT);
            }
            default:
                break;
        }
        return PURPLE_PALETTE.clone();
    }

    /** "#RRGGBB" or "RRGGBB" as RGB, or null. */
    public static Integer parseColor(String s) {
        String hex = s.trim();
        if (hex.startsWith("#")) hex = hex.substring(1);
        if (hex.length() != 6) return null;
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** The main colour (RGB) of a theme, for a colour swatch next to its name. */
    public static int swatch(String theme, int customColor) {
        return of(theme, customColor)[BORDER] & 0xFFFFFF;
    }

    private static int[] turned(float dHue, float satFactor) {
        int[] out = new int[SIZE];
        for (int i = 0; i < SIZE; i++) out[i] = turn(PURPLE_PALETTE[i], dHue, satFactor);
        return out;
    }

    /** One ARGB colour turned by {@code dHue} degrees, its saturation times {@code satFactor}, same lightness and alpha. */
    static int turn(int argb, float dHue, float satFactor) {
        float[] c = hsl(argb & 0xFFFFFF);
        float h = (c[0] + dHue) % 360f;
        if (h < 0f) h += 360f;
        float s = Math.max(0f, Math.min(1f, c[1] * satFactor));
        return (argb & 0xFF000000) | rgb(h, s, c[2]);
    }

    /** Hue (0..360), saturation and lightness (0..1) of an RGB colour. */
    static float[] hsl(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) / 2f;
        float d = max - min;
        if (d < 1e-6f) return new float[]{0f, 0f, l};
        float s = d / (1f - Math.abs(2f * l - 1f));
        float h;
        if (max == r) h = (g - b) / d;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h *= 60f;
        if (h < 0f) h += 360f;
        return new float[]{h, Math.min(1f, s), l};
    }

    static int rgb(float h, float s, float l) {
        float c = (1f - Math.abs(2f * l - 1f)) * s;
        float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
        float m = l - c / 2f;
        float r, g, b;
        int sector = (int) (h / 60f) % 6;
        switch (sector) {
            case 0 -> { r = c; g = x; b = 0f; }
            case 1 -> { r = x; g = c; b = 0f; }
            case 2 -> { r = 0f; g = c; b = x; }
            case 3 -> { r = 0f; g = x; b = c; }
            case 4 -> { r = x; g = 0f; b = c; }
            default -> { r = c; g = 0f; b = x; }
        }
        return (channel(r + m) << 16) | (channel(g + m) << 8) | channel(b + m);
    }

    private static int channel(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255f)));
    }
}
