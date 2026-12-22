package net.kasax.questsicons.packfix;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Reads the switches of the {@link PackFix pack fixes} from {@code config/questsicons/pack_options.json}:
 *
 * <pre>
 * "pack_fixes": {
 *   "axolotl_legacy_variant": true,
 *   "decocraft_sink_loop": true
 * }
 * </pre>
 *
 * The switches are read once when the game (or the server) starts, because the fixes are mixins: changing a switch
 * needs a restart. A missing file, a missing key or {@code false} keeps the fix off.
 * <p>
 * Read while the mixins are set up, before Minecraft has started: no Minecraft classes here.
 */
public final class PackFixes {
    static final Logger LOGGER = LoggerFactory.getLogger("questsicons");
    static final String KEY = "pack_fixes";
    /** The fixes in force in this game, set once by the mixin plugin. */
    private static volatile Set<PackFix> inForce = Set.of();

    private PackFixes() {
    }

    /** The fixes the text switches on. Unknown names and values that are not true/false are logged and ignored. */
    static Set<PackFix> parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Set<PackFix> on = EnumSet.noneOf(PackFix.class);
        JsonElement fixes = o.get(KEY);
        if (fixes == null) return on;
        if (!fixes.isJsonObject()) {
            LOGGER.warn("Pack option {} must be an object like {\"axolotl_legacy_variant\": true}, no pack fix is switched on", KEY);
            return on;
        }
        for (Map.Entry<String, JsonElement> e : fixes.getAsJsonObject().entrySet()) {
            if (e.getKey().startsWith("_")) continue; // comments
            PackFix fix = PackFix.byId(e.getKey());
            if (fix == null) {
                LOGGER.warn("Pack option {}: unknown fix '{}' (known: {})", KEY, e.getKey(), known());
                continue;
            }
            JsonElement v = e.getValue();
            if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean()) {
                if (v.getAsBoolean()) on.add(fix);
            } else {
                LOGGER.warn("Pack option {}: '{}' must be true or false, leaving it off", KEY, e.getKey());
            }
        }
        return on;
    }

    /** The fixes switched on in the file; none if it is missing or broken (with a line in the log). */
    static Set<PackFix> load(Path file) {
        if (!Files.isRegularFile(file)) return EnumSet.noneOf(PackFix.class);
        try {
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            LOGGER.warn("Could not read the pack fixes in {} ({}), all pack fixes stay off", file, e.toString());
            return EnumSet.noneOf(PackFix.class);
        }
    }

    /**
     * The fixes that are switched on and whose mods are all installed. Logs one line with what is switched on and
     * why a fix does nothing (a mod is missing); nothing when no fix is switched on.
     */
    static Set<PackFix> active(Set<PackFix> switchedOn, Predicate<String> modLoaded, Path file) {
        Set<PackFix> active = EnumSet.noneOf(PackFix.class);
        if (switchedOn.isEmpty()) return active;
        List<String> report = new ArrayList<>();
        for (PackFix fix : switchedOn) {
            List<String> missing = fix.mods().stream().filter(m -> !modLoaded.test(m)).toList();
            if (missing.isEmpty()) {
                active.add(fix);
                report.add(fix.id());
            } else {
                report.add(fix.id() + " (does nothing: " + String.join(", ", missing) + " not installed)");
            }
        }
        LOGGER.info("Pack fixes switched on in {}: {}", file, String.join(", ", report));
        return active;
    }

    static void setInForce(Set<PackFix> fixes) {
        inForce = Set.copyOf(fixes);
    }

    /** True when the pack switched the fix on and the mods it fixes are installed (known from the start of the game). */
    public static boolean isInForce(PackFix fix) {
        return inForce.contains(fix);
    }

    static String known() {
        List<String> ids = new ArrayList<>();
        for (PackFix fix : PackFix.values()) ids.add(fix.id());
        return String.join(", ", ids);
    }
}
