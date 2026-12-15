package net.kasax.questsicons.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.quest.ThemePalette;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * The player's own settings, in {@code config/questsicons/client.json}. The quest book's "Theme" button writes it.
 *
 * <pre>
 * {
 *   "theme": "book",
 *   "theme_color": "#7E0CC9"
 * }
 * </pre>
 *
 * "theme": "book" (default: the theme the quest book sets, purple unless the pack changed it), a preset
 * ({@link ThemePalette#PRESETS}) or "custom" with "theme_color" as #RRGGBB.
 */
@Environment(EnvType.CLIENT)
public final class ClientSettings {
    /** Theme value: follow the quest book. */
    public static final String BOOK = "book";
    private static final String NAME = "config/questsicons/client.json";

    public static String theme = BOOK;
    public static int themeColor = ThemePalette.BASE_COLOR;

    private ClientSettings() {
    }

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("questsicons").resolve("client.json");
    }

    /** Reads the file (client start). A missing or broken file leaves the defaults (a broken one with a line in the log). */
    public static void load() {
        Path file = file();
        if (!Files.isRegularFile(file)) return;
        try {
            parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            QuestsIcons.LOGGER.warn("Could not read {} ({}), using the quest book's theme", file, e.toString());
        }
    }

    static void parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        JsonElement t = o.get("theme");
        if (t != null && t.isJsonPrimitive()) {
            String value = t.getAsString().trim().toLowerCase(Locale.ROOT);
            if (value.equals(BOOK) || ThemePalette.isKnown(value)) theme = value;
            else QuestsIcons.LOGGER.warn("{}: unknown theme '{}', using the quest book's theme (known: book, {}, custom)", NAME, value, String.join(", ", ThemePalette.PRESETS));
        }
        JsonElement c = o.get("theme_color");
        if (c != null && c.isJsonPrimitive()) {
            Integer rgb = ThemePalette.parseColor(c.getAsString());
            if (rgb != null) themeColor = rgb;
            else QuestsIcons.LOGGER.warn("{}: theme_color '{}' is not a colour like #2E86DE", NAME, c.getAsString());
        }
    }


    /** Sets the player's theme ("book", a preset or "custom" with an RGB colour) and saves the file. */
    public static void setTheme(String value, int color) {
        theme = value;
        themeColor = color & 0xFFFFFF;
        save();
    }

    private static void save() {
        JsonObject o = new JsonObject();
        o.addProperty("theme", theme);
        o.addProperty("theme_color", String.format(Locale.ROOT, "#%06X", themeColor));
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(o) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            QuestsIcons.LOGGER.warn("Could not save {} ({})", file, e.toString());
        }
    }
}
