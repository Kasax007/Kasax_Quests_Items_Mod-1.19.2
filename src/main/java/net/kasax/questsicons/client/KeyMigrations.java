package net.kasax.questsicons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kasax.questsicons.QuestsIcons;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Key migrations: a modpack moves key bindings to new keys once, in every game folder, without touching a key the
 * player chose. They are listed in the pack's {@code config/questsicons/pack_options.json}:
 *
 * <pre>
 * "key_migrations": [
 *   {
 *     "id": "spell-keys-1",
 *     "keys": {
 *       "key.loadToolbarActivator": {"from": "key.keyboard.x", "to": "key.keyboard.period"},
 *       "keybindings.spell_engine.spell_hotbar_1": {"from": "key.keyboard.unknown", "to": "key.keyboard.x"}
 *     }
 *   }
 * ]
 * </pre>
 *
 * The names are the ones in {@code options.txt} ({@code key_<binding>:<key>}). At the start of the game each
 * migration that has not run in this game folder runs once:
 * <ul>
 *   <li>a binding moves only if it is still on {@code from}, the key the pack had before (a player who changed it
 *       keeps their key);</li>
 *   <li>and only if {@code to} is then free: no other binding is on it, except bindings this migration moves away
 *       from it and the F3 debug combinations. A move that would share a key is left out, with the reason in the
 *       log. Two moves to the same key both stay out, and a move left out keeps its old key taken, so a move to
 *       that key stays out as well.</li>
 * </ul>
 * The ids that ran are kept in {@code config/questsicons/applied_key_migrations.txt} (the player's file, the pack
 * must not ship it). A migration runs once even if it moved nothing, so a key the player sets later is never moved
 * back; to change more keys in a later version, the pack adds a migration with a new id.
 */
public final class KeyMigrations {
    /** The key of an unbound binding in options.txt. */
    public static final String UNBOUND = "key.keyboard.unknown";
    static final String JOURNAL = "applied_key_migrations.txt";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    private static final Pattern KEY = Pattern.compile("[a-z0-9._]{1,64}");

    private KeyMigrations() {
    }

    public record Move(String binding, String from, String to) {
    }

    public record Migration(String id, List<Move> moves) {
    }

    /** What a migration does in one game folder: the moves to make and, per binding it leaves alone, why. */
    public record Plan(List<Move> moves, Map<String, String> kept) {
    }

    /**
     * The migrations in the text of pack_options.json, in their order. A migration with a mistake is left out as a
     * whole (it would move only some of the keys that belong together), with a warning in the log; so is a second
     * migration with an id already used.
     *
     * @throws com.google.gson.JsonParseException or IllegalStateException if the text is not a JSON object
     */
    public static List<Migration> parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonElement list = root.get("key_migrations");
        List<Migration> out = new ArrayList<>();
        if (list == null) return out;
        if (!list.isJsonArray()) {
            QuestsIcons.LOGGER.warn("Pack option key_migrations must be a list, ignoring it");
            return out;
        }
        Set<String> ids = new HashSet<>();
        int n = 0;
        for (JsonElement e : list.getAsJsonArray()) {
            n++;
            String problem = null;
            Migration m = null;
            try {
                m = migration(e);
            } catch (IllegalArgumentException ex) {
                problem = ex.getMessage();
            }
            if (m != null && !ids.add(m.id())) problem = "the id '" + m.id() + "' is used twice";
            if (problem != null) {
                QuestsIcons.LOGGER.warn("Pack option key_migrations, entry {}: {}; this migration is skipped", n, problem);
                continue;
            }
            out.add(m);
        }
        return out;
    }

    private static Migration migration(JsonElement e) {
        if (!e.isJsonObject()) throw new IllegalArgumentException("not an object");
        JsonObject o = e.getAsJsonObject();
        String id = text(o, "id");
        if (id == null || !ID.matcher(id).matches()) throw new IllegalArgumentException("\"id\" must be 1 to 64 letters, digits or . _ : -");
        JsonElement keys = o.get("keys");
        if (keys == null || !keys.isJsonObject() || keys.getAsJsonObject().isEmpty()) {
            throw new IllegalArgumentException("\"keys\" must name at least one key binding");
        }
        List<Move> moves = new ArrayList<>();
        for (Map.Entry<String, JsonElement> k : keys.getAsJsonObject().entrySet()) {
            String binding = k.getKey();
            if (binding.isBlank() || !k.getValue().isJsonObject()) {
                throw new IllegalArgumentException("\"" + binding + "\" must be {\"from\": ..., \"to\": ...}");
            }
            String from = text(k.getValue().getAsJsonObject(), "from");
            String to = text(k.getValue().getAsJsonObject(), "to");
            if (from == null || to == null || !KEY.matcher(from).matches() || !KEY.matcher(to).matches()) {
                throw new IllegalArgumentException("\"" + binding + "\" needs \"from\" and \"to\" as key names like key.keyboard.x or key.mouse.4");
            }
            moves.add(new Move(binding, from, to));
        }
        return new Migration(id, List.copyOf(moves));
    }

    private static String text(JsonObject o, String name) {
        JsonElement e = o.get(name);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }

    /**
     * Which moves of {@code m} to make, given the key of every binding in the game ({@code keys}: binding → key
     * name as in options.txt) and the bindings that never count as taking a key ({@code shared}, the F3 debug
     * combinations).
     */
    public static Plan plan(Migration m, Map<String, String> keys, Set<String> shared) {
        Map<String, String> kept = new LinkedHashMap<>();
        List<Move> moves = new ArrayList<>();
        for (Move mv : m.moves()) {
            String now = keys.get(mv.binding());
            if (now == null) {
                kept.put(mv.binding(), "no such key binding in this game");
            } else if (!now.equals(mv.from())) {
                kept.put(mv.binding(), "the player set it to " + now + " (the pack had " + mv.from() + ")");
            } else if (mv.from().equals(mv.to())) {
                kept.put(mv.binding(), "already on " + mv.to());
            } else {
                moves.add(mv);
            }
        }
        // Leave out every move whose new key is taken once the other moves are made; a move left out keeps its old
        // key, which can take the new key of another move, so repeat until nothing changes.
        while (true) {
            Map<String, String> after = new HashMap<>(keys);
            for (Move mv : moves) after.put(mv.binding(), mv.to());
            Map<Move, Set<String>> taken = new LinkedHashMap<>();
            for (Move mv : moves) {
                if (mv.to().equals(UNBOUND)) continue;
                Set<String> on = new TreeSet<>();
                for (Map.Entry<String, String> b : after.entrySet()) {
                    if (b.getValue().equals(mv.to()) && !b.getKey().equals(mv.binding()) && !shared.contains(b.getKey())) on.add(b.getKey());
                }
                if (!on.isEmpty()) taken.put(mv, on);
            }
            if (taken.isEmpty()) break;
            for (Map.Entry<Move, Set<String>> t : taken.entrySet()) {
                moves.remove(t.getKey());
                kept.put(t.getKey().binding(), t.getKey().to() + " is taken by " + String.join(", ", t.getValue()));
            }
        }
        return new Plan(List.copyOf(moves), kept);
    }

    /** {@code config/questsicons/applied_key_migrations.txt} in {@code configDir}. */
    public static Path journal(Path configDir) {
        return configDir.resolve("questsicons").resolve(JOURNAL);
    }

    /** The ids of the migrations that already ran (one per line, # starts a comment). Missing file: none. */
    public static Set<String> readJournal(Path file) {
        Set<String> ids = new LinkedHashSet<>();
        if (!Files.isRegularFile(file)) return ids;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int hash = line.indexOf('#');
                String id = (hash >= 0 ? line.substring(0, hash) : line).trim();
                if (!id.isEmpty()) ids.add(id);
            }
        } catch (IOException e) {
            QuestsIcons.LOGGER.warn("Could not read {} ({})", file, e.toString());
        }
        return ids;
    }

    /** Adds the ids to the journal (with a header when the file is new). */
    public static void writeJournal(Path file, List<String> lines) throws IOException {
        Files.createDirectories(file.getParent());
        StringBuilder text = new StringBuilder();
        if (!Files.isRegularFile(file)) {
            text.append("# Quest Icons: the key migrations of the modpack (pack_options.json, \"key_migrations\") that already ran in\n")
                    .append("# this game folder. Each runs once. Delete a line to run it again at the next start; it moves only keys that\n")
                    .append("# are still on the pack's old key.\n");
        }
        for (String line : lines) text.append(line).append('\n');
        Files.writeString(file, text, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
    }
}
