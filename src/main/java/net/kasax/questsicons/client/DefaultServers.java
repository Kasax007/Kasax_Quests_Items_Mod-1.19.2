package net.kasax.questsicons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kasax.questsicons.QuestsIcons;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Default servers: a modpack puts its own servers into the player's multiplayer list once, in every game folder,
 * without touching the servers the player has. They are listed in the pack's
 * {@code config/questsicons/pack_options.json}:
 *
 * <pre>
 * "default_servers": [
 *   {"id": "dreamcraft-community-server", "name": "Dreamcraft Community Server", "address": "209.102.254.137"}
 * ]
 * </pre>
 *
 * Optional: {@code "position": "top"} (the default) or {@code "bottom"}, and {@code "other_addresses": [...]}, further
 * addresses of the same server (a host name next to the number, for example), so that a player who has it under one of
 * those does not get it twice. At the start of the game each entry that has not run in this game folder runs once:
 * <ul>
 *   <li>if the list already has a server with this address or one of the other addresses (with or without the default
 *       port 25565), nothing changes: the player keeps their entry and its name;</li>
 *   <li>if the player once joined the address with Direct Connect (a hidden entry in servers.dat), that entry is
 *       shown, with the pack's name, as the game itself does when a player adds such a server;</li>
 *   <li>otherwise the server is added at the top (or the bottom) of the list. The player's servers keep their
 *       order.</li>
 * </ul>
 * The ids that ran are kept in {@code config/questsicons/applied_default_servers.txt} (the player's file, the pack
 * must not ship it). So a player who deletes the server does not get it back; to add another server in a later
 * version, the pack adds an entry with a new id. The pack must never ship servers.dat itself: it would replace the
 * player's list.
 */
public final class DefaultServers {
    static final String JOURNAL = "applied_default_servers.txt";
    /** The port the game uses when an address has none. */
    static final String DEFAULT_PORT = "25565";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    /** A host name, an IPv4 address or an IPv6 address in brackets, with an optional port. */
    private static final Pattern ADDRESS = Pattern.compile("[A-Za-z0-9._\\-\\[\\]:]{1,253}");

    private DefaultServers() {
    }

    /** @param others further addresses of the same server */
    public record Entry(String id, String name, String address, boolean top, List<String> others) {
        public Entry {
            others = List.copyOf(others);
        }

        public Entry(String id, String name, String address, boolean top) {
            this(id, name, address, top, List.of());
        }

        /** Whether {@code listed} is this server: its address or one of its other addresses. */
        public boolean isAt(String listed) {
            if (sameAddress(listed, address)) return true;
            for (String o : others) if (sameAddress(listed, o)) return true;
            return false;
        }
    }

    /** What an entry does in one game folder. */
    public enum Action {
        /** The list has the address already (the player's entry stays as it is). */
        ALREADY_LISTED,
        /** The server is not in the list: show a hidden Direct Connect entry with this address, or add a new one. */
        ADD
    }

    /**
     * The default servers in the text of pack_options.json, in their order. An entry with a mistake is left out,
     * with a warning in the log; so is a second entry with an id already used.
     *
     * @throws com.google.gson.JsonParseException or IllegalStateException if the text is not a JSON object
     */
    public static List<Entry> parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonElement list = root.get("default_servers");
        List<Entry> out = new ArrayList<>();
        if (list == null) return out;
        if (!list.isJsonArray()) {
            QuestsIcons.LOGGER.warn("Pack option default_servers must be a list, ignoring it");
            return out;
        }
        Set<String> ids = new HashSet<>();
        int n = 0;
        for (JsonElement e : list.getAsJsonArray()) {
            n++;
            String problem = null;
            Entry entry = null;
            try {
                entry = entry(e);
            } catch (IllegalArgumentException ex) {
                problem = ex.getMessage();
            }
            if (entry != null && !ids.add(entry.id())) problem = "the id '" + entry.id() + "' is used twice";
            if (problem != null) {
                QuestsIcons.LOGGER.warn("Pack option default_servers, entry {}: {}; this server is skipped", n, problem);
                continue;
            }
            out.add(entry);
        }
        return out;
    }

    private static Entry entry(JsonElement e) {
        if (!e.isJsonObject()) throw new IllegalArgumentException("not an object");
        JsonObject o = e.getAsJsonObject();
        String id = text(o, "id");
        if (id == null || !ID.matcher(id).matches()) throw new IllegalArgumentException("\"id\" must be 1 to 64 letters, digits or . _ : -");
        String name = text(o, "name");
        if (name == null || name.isBlank() || name.length() > 64) throw new IllegalArgumentException("\"name\" must be a text of 1 to 64 characters");
        String address = text(o, "address");
        if (address == null || !ADDRESS.matcher(address).matches()) {
            throw new IllegalArgumentException("\"address\" must be a server address like play.example.com or 203.0.113.5:25565");
        }
        String position = o.has("position") ? text(o, "position") : "top";
        if (!"top".equals(position) && !"bottom".equals(position)) throw new IllegalArgumentException("\"position\" must be \"top\" or \"bottom\"");
        return new Entry(id, name.strip(), address, "top".equals(position), others(o));
    }

    private static List<String> others(JsonObject o) {
        JsonElement list = o.get("other_addresses");
        if (list == null) return List.of();
        String problem = "\"other_addresses\" must be a list of server addresses";
        if (!list.isJsonArray()) throw new IllegalArgumentException(problem);
        List<String> out = new ArrayList<>();
        for (JsonElement e : list.getAsJsonArray()) {
            String a = e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
            if (a == null || !ADDRESS.matcher(a).matches()) throw new IllegalArgumentException(problem);
            out.add(a);
        }
        return out;
    }

    private static String text(JsonObject o, String name) {
        JsonElement e = o.get(name);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }

    /** An address the way the game compares it: no spaces, no case, no trailing dot, no default port. */
    public static String normalize(String address) {
        String a = address.strip().toLowerCase(Locale.ROOT);
        String port = "";
        int colon = a.lastIndexOf(':');
        // A port follows the last colon, unless the colon belongs to a bare IPv6 address (more than one colon, no brackets).
        if (colon >= 0 && (a.indexOf(':') == colon || a.startsWith("["))) {
            if (a.lastIndexOf(']') < colon) {
                port = a.substring(colon + 1);
                a = a.substring(0, colon);
            }
        }
        while (a.endsWith(".")) a = a.substring(0, a.length() - 1);
        return port.isEmpty() || port.equals(DEFAULT_PORT) ? a : a + ":" + port;
    }

    public static boolean sameAddress(String a, String b) {
        return normalize(a).equals(normalize(b));
    }

    /** The spellings of the address that the game's own lookups (exact text) can meet: as written, with and without the default port. */
    public static List<String> spellings(String address) {
        Set<String> out = new LinkedHashSet<>();
        out.add(address);
        String n = normalize(address);
        out.add(n);
        if (!n.endsWith(":" + DEFAULT_PORT) && (n.indexOf(':') < 0 || n.startsWith("[") && n.endsWith("]"))) out.add(n + ":" + DEFAULT_PORT);
        return List.copyOf(out);
    }

    /** Every spelling under which a hidden Direct Connect entry of this server can be stored, its own address first. */
    public static List<String> spellings(Entry e) {
        Set<String> out = new LinkedHashSet<>(spellings(e.address()));
        for (String o : e.others()) out.addAll(spellings(o));
        return List.copyOf(out);
    }

    /** What {@code e} does, given the addresses of the servers in the list the player sees. */
    public static Action plan(Entry e, List<String> listed) {
        for (String a : listed) if (a != null && e.isAt(a)) return Action.ALREADY_LISTED;
        return Action.ADD;
    }

    /** {@code config/questsicons/applied_default_servers.txt} in {@code configDir}. */
    public static Path journal(Path configDir) {
        return configDir.resolve("questsicons").resolve(JOURNAL);
    }

    /** The ids of the entries that already ran (one per line, # starts a comment). Missing file: none. */
    public static Set<String> readJournal(Path file) {
        return KeyMigrations.readJournal(file);
    }

    /** Adds the ids to the journal (with a header when the file is new). */
    public static void writeJournal(Path file, List<String> lines) throws IOException {
        Files.createDirectories(file.getParent());
        StringBuilder text = new StringBuilder();
        if (!Files.isRegularFile(file)) {
            text.append("# Quest Icons: the servers of the modpack (pack_options.json, \"default_servers\") already put into the\n")
                    .append("# multiplayer list of this game folder. Each is added once: a server you delete stays deleted. Delete a\n")
                    .append("# line to add that server again at the next start.\n");
        }
        for (String line : lines) text.append(line).append('\n');
        Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
