package net.kasax.questsicons.packfix;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pack fix {@code missing_names}: texts a mod forgot in its language file, written by the pack into
 * {@code config/questsicons/pack_options.json}:
 *
 * <pre>
 * "pack_fixes": {"missing_names": true},
 * "missing_names": {"item.some_mod.some_item": "Some Item"}
 * </pre>
 *
 * A name is only filled in where neither the player's language nor English has one, so a mod that adds the text later
 * wins, and so does every resource pack.
 */
public final class MissingNames {
    static final String KEY = "missing_names";
    private static volatile Map<String, String> names = Map.of();

    private MissingNames() {
    }

    /** The names in the text; an entry that is not a text is logged and left out. */
    static Map<String, String> parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Map<String, String> out = new LinkedHashMap<>();
        JsonElement list = o.get(KEY);
        if (list == null) return out;
        if (!list.isJsonObject()) {
            PackFixes.LOGGER.warn("Pack option {} must be an object like {\"item.some_mod.some_item\": \"Some Item\"}", KEY);
            return out;
        }
        for (Map.Entry<String, JsonElement> e : list.getAsJsonObject().entrySet()) {
            if (e.getKey().startsWith("_")) continue; // comments
            JsonElement v = e.getValue();
            if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString() && !v.getAsString().isBlank()) {
                out.put(e.getKey(), v.getAsString());
            } else {
                PackFixes.LOGGER.warn("Pack option {}: '{}' must be a text, leaving it out", KEY, e.getKey());
            }
        }
        return out;
    }

    /** Reads the names once at the start of the game; none if the file is missing or broken. */
    static void load(Path file) {
        try {
            names = Files.isRegularFile(file) ? Map.copyOf(parse(Files.readString(file, StandardCharsets.UTF_8))) : Map.of();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            PackFixes.LOGGER.warn("Could not read {} in {} ({})", KEY, file, e.toString());
            names = Map.of();
        }
    }

    /** Fills the names into the texts of a language that was just loaded; what is already there stays. */
    public static void fill(Map<String, String> texts) {
        int n = fill(names, texts);
        if (n > 0) PackFixes.LOGGER.info("Pack fix missing_names: filled in {} of {} names", n, names.size());
    }

    static int fill(Map<String, String> names, Map<String, String> texts) {
        int n = 0;
        for (Map.Entry<String, String> e : names.entrySet()) {
            if (texts.putIfAbsent(e.getKey(), e.getValue()) == null) n++;
        }
        return n;
    }
}
