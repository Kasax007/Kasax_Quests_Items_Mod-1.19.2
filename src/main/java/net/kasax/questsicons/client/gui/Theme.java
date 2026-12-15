package net.kasax.questsicons.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.kasax.questsicons.client.ClientQuests;
import net.kasax.questsicons.client.ClientSettings;
import net.kasax.questsicons.quest.QuestBook;
import net.kasax.questsicons.quest.ThemePalette;
import net.minecraft.network.chat.Component;

/**
 * The colours the quest book and the editor screens draw with. {@link #update()} picks the theme before each frame:
 * the player's own choice ({@link ClientSettings}, button "Theme" in the quest book) or, with "book" or when the book
 * does not allow own choices, the theme of the quest book (book settings, set by the pack). The values start as the
 * purple look.
 */
@Environment(EnvType.CLIENT)
public final class Theme {
    public static int BG_TOP = 0xF0120A1E;
    public static int BG_BOTTOM = 0xF00A0612;
    public static int PANEL = 0xF0160E24;
    public static int PANEL_LIGHT = 0xF0221636;
    public static int BORDER = 0xFF7E0CC9;
    public static int ACCENT = 0xFFC084FC;
    public static int TEXT = 0xFFF3E8FF;
    public static int MUTED = 0xFF9C8DB0;
    public static int LOCKED = 0xFF5A5468;
    public static int AVAILABLE = 0xFFE7D4FF;
    public static int BUTTON = 0xFF261839;
    public static int BUTTON_HOVER = 0xFF3A2358;
    public static int BUTTON_BORDER = 0xFF5B3A86;
    public static int BUTTON_DISABLED_BORDER = 0xFF3A2C4C;
    public static int CELL = 0xFF1C1230;
    public static int CELL_BORDER = 0xFF3A2858;
    public static int POPUP = 0xF8140C22;
    public static int CHAPTER_TEXT = 0xFFD6C8EA;
    public static int LINE_TEXT = 0xFFE6DCF5;
    public static int DEPENDENCY = 0xFF4A4458;
    public static int DIM = 0xFF8A8494;
    public static int TINT_SOFT = 0x407E0CC9;
    public static int TINT = 0x607E0CC9;
    public static int TINT_STRONG = 0x807E0CC9;
    public static int SCROLLBAR = 0xA0C084FC;

    private static String applied = ThemePalette.PURPLE;
    private static int appliedColor = ThemePalette.BASE_COLOR;

    private Theme() {
    }

    /** Whether the player's own choice counts: the book may lock its theme ("Theme button: No" in the book settings). */
    public static boolean playerMayChoose() {
        QuestBook b = ClientQuests.book;
        return b == null || b.allowPlayerTheme;
    }

    private static boolean followsBook() {
        return ClientSettings.theme.equals(ClientSettings.BOOK) || !playerMayChoose();
    }

    /** The name of the theme in use now. */
    static String current() {
        return followsBook() ? bookTheme() : ClientSettings.theme;
    }

    /** The RGB colour of the theme in use now (only counts for "custom"). */
    static int currentColor() {
        if (!followsBook()) return ClientSettings.themeColor;
        QuestBook b = ClientQuests.book;
        return b != null ? b.themeColor : ThemePalette.BASE_COLOR;
    }

    static String bookTheme() {
        QuestBook b = ClientQuests.book;
        return b != null ? b.theme : ThemePalette.PURPLE;
    }

    /** Switches the colours to the current theme if it changed (cheap: called before every frame). */
    public static void update() {
        String theme = current();
        int color = currentColor();
        if (theme.equals(applied) && (!theme.equals(ThemePalette.CUSTOM) || color == appliedColor)) return;
        int[] p = ThemePalette.of(theme, color);
        BG_TOP = p[ThemePalette.BG_TOP];
        BG_BOTTOM = p[ThemePalette.BG_BOTTOM];
        PANEL = p[ThemePalette.PANEL];
        PANEL_LIGHT = p[ThemePalette.PANEL_LIGHT];
        BORDER = p[ThemePalette.BORDER];
        ACCENT = p[ThemePalette.ACCENT];
        TEXT = p[ThemePalette.TEXT];
        MUTED = p[ThemePalette.MUTED];
        LOCKED = p[ThemePalette.LOCKED];
        AVAILABLE = p[ThemePalette.AVAILABLE];
        BUTTON = p[ThemePalette.BUTTON];
        BUTTON_HOVER = p[ThemePalette.BUTTON_HOVER];
        BUTTON_BORDER = p[ThemePalette.BUTTON_BORDER];
        BUTTON_DISABLED_BORDER = p[ThemePalette.BUTTON_DISABLED_BORDER];
        CELL = p[ThemePalette.CELL];
        CELL_BORDER = p[ThemePalette.CELL_BORDER];
        POPUP = p[ThemePalette.POPUP];
        CHAPTER_TEXT = p[ThemePalette.CHAPTER_TEXT];
        LINE_TEXT = p[ThemePalette.LINE_TEXT];
        DEPENDENCY = p[ThemePalette.DEPENDENCY];
        DIM = p[ThemePalette.DIM];
        TINT_SOFT = p[ThemePalette.TINT_SOFT];
        TINT = p[ThemePalette.TINT];
        TINT_STRONG = p[ThemePalette.TINT_STRONG];
        SCROLLBAR = p[ThemePalette.SCROLLBAR];
        applied = theme;
        appliedColor = color;
    }

    /** The name of a theme ("purple", ..., "custom"). */
    static Component name(String theme) {
        return Component.translatable("questsicons.theme." + theme);
    }

    /** "■ name" with the square in the theme's main colour. */
    static Component swatch(String theme, int color, Component name) {
        return Component.empty()
                .append(Component.literal("■ ").withColor(ThemePalette.swatch(theme, color)))
                .append(name);
    }
}
