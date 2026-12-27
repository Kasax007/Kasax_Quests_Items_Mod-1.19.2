package net.kasax.questsicons.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.kasax.questsicons.QuestsIcons;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Options a modpack sets for Quest Icons in {@code config/questsicons/pack_options.json}. They are for the pack maker,
 * not for the player: the file is read on the server (in singleplayer that is the player's own game) each time it
 * starts. Without the file every option keeps its default and Quest Icons changes nothing.
 *
 * <pre>
 * {
 *   "upgraded_iron_chests_tidy": "off_by_default"
 * }
 * </pre>
 *
 * The same file holds {@code "pack_fixes"} (fixes for other mods, read once at game start because they are mixins:
 * see {@link net.kasax.questsicons.packfix.PackFixes}), {@code "pack_recipes"} (recipes for things of other mods, see
 * {@link PackRecipes}), {@code "presents"} (see {@link Presents}) and, on the client, {@code "key_migrations"} and
 * {@code "default_servers"}.
 */
public record PackOptions(boolean ironChestsTidyOffByDefault) {
    public static final PackOptions DEFAULT = new PackOptions(false);

    /** "upgraded_iron_chests_tidy": "keep" (default) leaves the chest mod alone, "off_by_default" see {@link net.kasax.questsicons.compat.UpgradedIronChests}. */
    static final String IRON_CHESTS_TIDY = "upgraded_iron_chests_tidy";

    private static PackOptions current = DEFAULT;

    public static PackOptions get() {
        return current;
    }

    /** {@code config/questsicons/pack_options.json} */
    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("questsicons").resolve("pack_options.json");
    }

    /** Reads the file again (server start). A missing file means the defaults; a broken one too, with a line in the log. */
    public static void reload() {
        current = load(file());
    }

    static PackOptions load(Path file) {
        if (!Files.isRegularFile(file)) return DEFAULT;
        try {
            PackOptions options = parse(Files.readString(file, StandardCharsets.UTF_8));
            QuestsIcons.LOGGER.info("Pack options from {}: {}", file, options);
            return options;
        } catch (IOException | JsonParseException | IllegalStateException e) {
            QuestsIcons.LOGGER.warn("Could not read the pack options in {} ({}), using the defaults", file, e.toString());
            return DEFAULT;
        }
    }

    /** @throws JsonParseException or IllegalStateException if the text is not a JSON object */
    static PackOptions parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        boolean tidyOff = false;
        JsonElement tidy = o.get(IRON_CHESTS_TIDY);
        if (tidy != null && tidy.isJsonPrimitive()) {
            String value = tidy.getAsString();
            if (value.equals("off_by_default")) tidyOff = true;
            else if (!value.equals("keep")) QuestsIcons.LOGGER.warn("Pack option {}: unknown value '{}', using 'keep' (known: keep, off_by_default)", IRON_CHESTS_TIDY, value);
        } else if (tidy != null) {
            QuestsIcons.LOGGER.warn("Pack option {} must be a text (keep or off_by_default), using 'keep'", IRON_CHESTS_TIDY);
        }
        return new PackOptions(tidyOff);
    }
}
