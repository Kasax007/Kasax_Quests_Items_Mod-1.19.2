package net.kasax.questsicons.quest;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The quest book's colour themes: purple stays the original look, every theme stays readable. */
class ThemePaletteTest {
    /** Some colours a player might type for "custom": strong, pale, dark, grey, the purple itself. */
    private static final int[] CUSTOM_COLORS = {0x2E7D32, 0x2E86DE, 0xFFFF00, 0xFFC0CB, 0x5D4037, 0x000000, 0xFFFFFF, 0x808080, 0x00FFAA, 0x7E0CC8};

    @Test
    void purpleIsTheOriginalLook() {
        int[] p = ThemePalette.of(ThemePalette.PURPLE, 0);
        assertEquals(ThemePalette.SIZE, p.length);
        assertEquals(0xF0120A1E, p[ThemePalette.BG_TOP]);
        assertEquals(0xFF7E0CC9, p[ThemePalette.BORDER]);
        assertEquals(0xFFC084FC, p[ThemePalette.ACCENT]);
        assertEquals(0xFFF3E8FF, p[ThemePalette.TEXT]);
        assertEquals(0x607E0CC9, p[ThemePalette.TINT]);
        // A custom theme in the purple's own colour and unknown names give exactly the original look.
        assertArrayEquals(p, ThemePalette.of(ThemePalette.CUSTOM, ThemePalette.BASE_COLOR));
        assertArrayEquals(p, ThemePalette.of("lilac", 0x123456));
        assertArrayEquals(p, ThemePalette.of("", 0));
    }

    @Test
    void ofGivesACopy() {
        ThemePalette.of(ThemePalette.PURPLE, 0)[ThemePalette.BORDER] = 0;
        assertEquals(0xFF7E0CC9, ThemePalette.of(ThemePalette.PURPLE, 0)[ThemePalette.BORDER]);
    }

    @Test
    void knownNames() {
        for (String t : ThemePalette.PRESETS) assertTrue(ThemePalette.isKnown(t), t);
        assertTrue(ThemePalette.isKnown(ThemePalette.CUSTOM));
        assertFalse(ThemePalette.isKnown("book"));
        assertFalse(ThemePalette.isKnown("Blue"));
        assertEquals(ThemePalette.PURPLE, ThemePalette.PRESETS.getFirst());
    }

    @Test
    void presetsHaveTheirColour() {
        assertHue(218, ThemePalette.of("blue", 0));
        assertHue(186, ThemePalette.of("cyan", 0));
        assertHue(138, ThemePalette.of("green", 0));
        assertHue(356, ThemePalette.of("red", 0));
        assertHue(26, ThemePalette.of("orange", 0));
        assertHue(322, ThemePalette.of("pink", 0));
        float[] gray = ThemePalette.hsl(ThemePalette.of("gray", 0)[ThemePalette.BORDER] & 0xFFFFFF);
        assertTrue(gray[1] < 0.15f, "gray is nearly without colour: " + gray[1]);
        // A custom colour gives its hue: dark green and a blue.
        assertHue(ThemePalette.hsl(0x2E7D32)[0], ThemePalette.of(ThemePalette.CUSTOM, 0x2E7D32));
        assertHue(ThemePalette.hsl(0x2E86DE)[0], ThemePalette.of(ThemePalette.CUSTOM, 0x2E86DE));
    }

    private static void assertHue(float expected, int[] palette) {
        float h = ThemePalette.hsl(palette[ThemePalette.BORDER] & 0xFFFFFF)[0];
        float d = Math.abs(h - expected) % 360f;
        assertTrue(Math.min(d, 360f - d) < 3f, "hue " + h + " instead of " + expected);
    }

    @Test
    void everyThemeKeepsAlphaAndLightness() {
        int[] purple = ThemePalette.of(ThemePalette.PURPLE, 0);
        for (int[] p : allPalettes()) {
            for (int i = 0; i < ThemePalette.SIZE; i++) {
                assertEquals(purple[i] >>> 24, p[i] >>> 24, "alpha of colour " + i);
                float l0 = ThemePalette.hsl(purple[i] & 0xFFFFFF)[2];
                float l1 = ThemePalette.hsl(p[i] & 0xFFFFFF)[2];
                assertEquals(l0, l1, 0.012f, "lightness of colour " + i);
            }
        }
    }

    @Test
    void textStaysReadable() {
        for (int[] p : allPalettes()) {
            for (int bg : new int[]{p[ThemePalette.PANEL], p[ThemePalette.PANEL_LIGHT], p[ThemePalette.BG_TOP], p[ThemePalette.BUTTON], p[ThemePalette.BUTTON_HOVER]}) {
                assertTrue(contrast(p[ThemePalette.TEXT], bg) >= 7, "text " + hex(p[ThemePalette.TEXT]) + " on " + hex(bg));
                assertTrue(contrast(p[ThemePalette.ACCENT], bg) >= 4.5, "accent " + hex(p[ThemePalette.ACCENT]) + " on " + hex(bg));
                assertTrue(contrast(p[ThemePalette.CHAPTER_TEXT], bg) >= 4.5, "chapter names " + hex(p[ThemePalette.CHAPTER_TEXT]) + " on " + hex(bg));
            }
            assertTrue(contrast(p[ThemePalette.MUTED], p[ThemePalette.PANEL]) >= 4.5, "muted text " + hex(p[ThemePalette.MUTED]));
            assertTrue(contrast(p[ThemePalette.LINE_TEXT], p[ThemePalette.PANEL]) >= 7, "panel text " + hex(p[ThemePalette.LINE_TEXT]));
        }
    }

    @Test
    void swatchIsTheBorderColour() {
        for (String t : ThemePalette.PRESETS) assertEquals(ThemePalette.of(t, 0)[ThemePalette.BORDER] & 0xFFFFFF, ThemePalette.swatch(t, 0));
        assertEquals(ThemePalette.BASE_COLOR, ThemePalette.swatch(ThemePalette.PURPLE, 0));
        assertEquals(ThemePalette.of(ThemePalette.CUSTOM, 0x2E7D32)[ThemePalette.BORDER] & 0xFFFFFF, ThemePalette.swatch(ThemePalette.CUSTOM, 0x2E7D32));
    }

    @Test
    void colours() {
        assertEquals(0x7E0CC9, ThemePalette.parseColor("#7E0CC9"));
        assertEquals(0x7E0CC9, ThemePalette.parseColor(" 7e0cc9 "));
        assertNull(ThemePalette.parseColor("#7E0CC"));
        assertNull(ThemePalette.parseColor("#GG0000"));
        assertNull(ThemePalette.parseColor("0x7E0CC9"));
        assertNull(ThemePalette.parseColor(""));
    }

    @Test
    void bookDataKeepsTheTheme() {
        QuestBook b = new QuestBook();
        assertEquals(ThemePalette.PURPLE, b.theme);
        assertFalse(b.writeData().contains("theme"), "purple is not written");
        b.theme = "green";
        b.themeColor = 0x123456;
        CompoundTag t = b.writeData();
        assertEquals("green", t.getStringOr("theme", ""));
        assertFalse(t.contains("theme_color"), "the colour only counts for custom");
        b.theme = ThemePalette.CUSTOM;
        QuestBook c = new QuestBook();
        c.readData(b.writeData());
        assertEquals(ThemePalette.CUSTOM, c.theme);
        assertEquals(0x123456, c.themeColor);
        assertTrue(c.allowPlayerTheme, "players may pick their own theme unless the pack says no");
        assertFalse(b.writeData().contains("allow_player_theme"), "the default is not written");
        b.allowPlayerTheme = false;
        c.readData(b.writeData());
        assertFalse(c.allowPlayerTheme);
    }

    @Test
    void handWrittenBookData() {
        QuestBook b = new QuestBook();
        CompoundTag t = new CompoundTag();
        t.putString("theme", " Custom ");
        t.putString("theme_color", "#2E7D32");
        b.readData(t);
        assertEquals(ThemePalette.CUSTOM, b.theme);
        assertEquals(0x2E7D32, b.themeColor);
        t.putString("theme", "lilac");
        t.putInt("theme_color", 0xFF00FF00);
        b.readData(t);
        assertEquals(ThemePalette.PURPLE, b.theme);
        assertEquals(0x00FF00, b.themeColor);
    }

    @Test
    void colourMathsRoundTrips() {
        for (int rgb : new int[]{0x7E0CC9, 0x000000, 0xFFFFFF, 0xFF0000, 0x00FF00, 0x0000FF, 0x123456, 0xC084FC}) {
            float[] c = ThemePalette.hsl(rgb);
            int back = ThemePalette.rgb(c[0], c[1], c[2]);
            for (int shift = 0; shift <= 16; shift += 8) {
                assertTrue(Math.abs(((rgb >> shift) & 255) - ((back >> shift) & 255)) <= 1, Integer.toHexString(rgb) + " -> " + Integer.toHexString(back));
            }
        }
    }

    private static List<int[]> allPalettes() {
        List<int[]> out = new ArrayList<>();
        for (String t : ThemePalette.PRESETS) out.add(ThemePalette.of(t, 0));
        for (int c : CUSTOM_COLORS) out.add(ThemePalette.of(ThemePalette.CUSTOM, c));
        return out;
    }

    /** WCAG contrast ratio of two colours (a translucent background is taken as if on black, as in the book). */
    private static double contrast(int fg, int bg) {
        double a = luminance(fg);
        double b = luminance(bg);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(int argb) {
        double alpha = (argb >>> 24) / 255.0;
        double r = lin(((argb >> 16) & 255) / 255.0 * alpha);
        double g = lin(((argb >> 8) & 255) / 255.0 * alpha);
        double b = lin((argb & 255) / 255.0 * alpha);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double lin(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static String hex(int argb) {
        return String.format("#%08X", argb);
    }
}
