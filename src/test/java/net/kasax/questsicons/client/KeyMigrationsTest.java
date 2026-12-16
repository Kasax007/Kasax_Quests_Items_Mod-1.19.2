package net.kasax.questsicons.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Key migrations of a modpack: they move keys the player never touched and nothing else. */
class KeyMigrationsTest {
    /** Dreamcraft's spell keys (V1.6.12): spell hotbar 1-4 on X, Z, Caps Lock, mouse 4, and what was on X and Z moves. */
    static final String SPELL_KEYS = """
            {
              "upgraded_iron_chests_tidy": "off_by_default",
              "key_migrations": [
                {
                  "id": "dreamcraft-spell-keys",
                  "keys": {
                    "key.loadToolbarActivator": {"from": "key.keyboard.x", "to": "key.keyboard.period"},
                    "key.effortlessbuilding.undo.desc": {"from": "key.keyboard.z", "to": "key.keyboard.minus"},
                    "key.travelersbackpack.cycle_tool": {"from": "key.keyboard.z", "to": "key.keyboard.grave.accent"},
                    "gui.xaero_enlarge_map": {"from": "key.keyboard.z", "to": "key.keyboard.left.bracket"},
                    "keybindings.spell_engine.spell_hotbar_1": {"from": "key.keyboard.unknown", "to": "key.keyboard.x"},
                    "keybindings.spell_engine.spell_hotbar_2": {"from": "key.keyboard.unknown", "to": "key.keyboard.z"},
                    "keybindings.spell_engine.spell_hotbar_3": {"from": "key.keyboard.unknown", "to": "key.keyboard.caps.lock"},
                    "keybindings.spell_engine.spell_hotbar_4": {"from": "key.keyboard.unknown", "to": "key.mouse.4"}
                  }
                }
              ]
            }""";

    /** The keys of a game that never changed them (from the pack's options.txt), the F3 combination on X included. */
    static Map<String, String> packDefaults() {
        Map<String, String> k = new HashMap<>();
        k.put("key.loadToolbarActivator", "key.keyboard.x");
        k.put("key.debug.improvedTransparency", "key.keyboard.x");
        k.put("key.effortlessbuilding.undo.desc", "key.keyboard.z");
        k.put("key.effortlessbuilding.redo.desc", "key.keyboard.y");
        k.put("key.travelersbackpack.cycle_tool", "key.keyboard.z");
        k.put("gui.xaero_enlarge_map", "key.keyboard.z");
        for (int i = 1; i <= 9; i++) k.put("keybindings.spell_engine.spell_hotbar_" + i, KeyMigrations.UNBOUND);
        k.put("keybindings.spell_engine.bypass_spell_hotbar", "key.keyboard.left.alt");
        k.put("key.pingwheel.ping_location", "key.mouse.5");
        k.put("key.push_to_talk", KeyMigrations.UNBOUND);
        k.put("key.voice_chat", "key.keyboard.v");
        k.put("key.hotbar.1", "key.keyboard.1");
        return k;
    }

    static final Set<String> DEBUG = Set.of("key.debug.improvedTransparency");

    static KeyMigrations.Migration spellKeys() {
        List<KeyMigrations.Migration> all = KeyMigrations.parse(SPELL_KEYS);
        assertEquals(1, all.size());
        return all.getFirst();
    }

    static Map<String, String> after(KeyMigrations.Plan plan, Map<String, String> keys) {
        Map<String, String> k = new HashMap<>(keys);
        for (KeyMigrations.Move mv : plan.moves()) k.put(mv.binding(), mv.to());
        return k;
    }

    @Test
    void readsTheMigrations() {
        KeyMigrations.Migration m = spellKeys();
        assertEquals("dreamcraft-spell-keys", m.id());
        assertEquals(8, m.moves().size());
        assertEquals(new KeyMigrations.Move("key.loadToolbarActivator", "key.keyboard.x", "key.keyboard.period"), m.moves().getFirst());
        assertEquals(List.of(), KeyMigrations.parse("{\"upgraded_iron_chests_tidy\": \"keep\"}"));
    }

    @Test
    void leavesOutAMigrationWithAMistake() {
        String ok = "{\"id\": \"a\", \"keys\": {\"key.x\": {\"from\": \"key.keyboard.x\", \"to\": \"key.keyboard.y\"}}}";
        assertEquals(List.of(), KeyMigrations.parse("{\"key_migrations\": {\"id\": \"a\"}}"));
        assertEquals(List.of("a"), ids("[" + ok + ", " + ok + "]"));
        assertEquals(List.of("a"), ids("[" + ok + ", {\"id\": \"b c\", \"keys\": {\"key.x\": {\"from\": \"key.keyboard.x\", \"to\": \"key.keyboard.y\"}}}]"));
        assertEquals(List.of("a"), ids("[" + ok + ", {\"id\": \"b\", \"keys\": {}}]"));
        assertEquals(List.of("a"), ids("[" + ok + ", {\"id\": \"b\", \"keys\": {\"key.x\": {\"from\": \"key.keyboard.x\"}}}]"));
        assertEquals(List.of("a"), ids("[" + ok + ", {\"id\": \"b\", \"keys\": {\"key.x\": {\"from\": \"key.keyboard.x\", \"to\": \"X\"}}}]"));
        assertEquals(List.of("a"), ids("[" + ok + ", {\"id\": \"b\", \"keys\": {\"key.x\": \"key.keyboard.y\"}}, 3]"));
    }

    static List<String> ids(String list) {
        return KeyMigrations.parse("{\"key_migrations\": " + list + "}").stream().map(KeyMigrations.Migration::id).toList();
    }

    @Test
    void untouchedGameGetsAllNewKeys() {
        KeyMigrations.Plan plan = KeyMigrations.plan(spellKeys(), packDefaults(), DEBUG);
        assertEquals(8, plan.moves().size(), plan.kept().toString());
        Map<String, String> k = after(plan, packDefaults());
        assertEquals("key.keyboard.x", k.get("keybindings.spell_engine.spell_hotbar_1"));
        assertEquals("key.keyboard.z", k.get("keybindings.spell_engine.spell_hotbar_2"));
        assertEquals("key.keyboard.caps.lock", k.get("keybindings.spell_engine.spell_hotbar_3"));
        assertEquals("key.mouse.4", k.get("keybindings.spell_engine.spell_hotbar_4"));
        assertEquals("key.keyboard.period", k.get("key.loadToolbarActivator"));
        assertEquals("key.keyboard.minus", k.get("key.effortlessbuilding.undo.desc"));
        assertEquals("key.keyboard.grave.accent", k.get("key.travelersbackpack.cycle_tool"));
        assertEquals("key.keyboard.left.bracket", k.get("gui.xaero_enlarge_map"));
        assertEquals(KeyMigrations.UNBOUND, k.get("keybindings.spell_engine.spell_hotbar_5"));
        assertEquals("key.keyboard.x", k.get("key.debug.improvedTransparency"));
    }

    @Test
    void aKeyThePlayerChoseStays() {
        Map<String, String> keys = packDefaults();
        keys.put("keybindings.spell_engine.spell_hotbar_1", "key.keyboard.g");
        keys.put("key.loadToolbarActivator", "key.keyboard.k");
        KeyMigrations.Plan plan = KeyMigrations.plan(spellKeys(), keys, DEBUG);
        Map<String, String> k = after(plan, keys);
        assertEquals("key.keyboard.g", k.get("keybindings.spell_engine.spell_hotbar_1"));
        assertEquals("key.keyboard.k", k.get("key.loadToolbarActivator"));
        assertTrue(plan.kept().get("keybindings.spell_engine.spell_hotbar_1").startsWith("the player set it to key.keyboard.g"));
        assertEquals("key.keyboard.z", k.get("keybindings.spell_engine.spell_hotbar_2"));
        assertEquals(6, plan.moves().size());
    }

    @Test
    void neverPutsTwoBindingsOnOneKey() {
        // The player put their own binding on the key the toolbar activator should move to: the activator stays on X,
        // so spell slot 1 does not get X either.
        Map<String, String> keys = packDefaults();
        keys.put("key.xaero_waypoint", "key.keyboard.period");
        KeyMigrations.Plan plan = KeyMigrations.plan(spellKeys(), keys, DEBUG);
        Map<String, String> k = after(plan, keys);
        assertEquals("key.keyboard.x", k.get("key.loadToolbarActivator"));
        assertEquals(KeyMigrations.UNBOUND, k.get("keybindings.spell_engine.spell_hotbar_1"));
        assertEquals("key.keyboard.period is taken by key.xaero_waypoint", plan.kept().get("key.loadToolbarActivator"));
        assertEquals("key.keyboard.x is taken by key.loadToolbarActivator", plan.kept().get("keybindings.spell_engine.spell_hotbar_1"));
        assertEquals("key.keyboard.z", k.get("keybindings.spell_engine.spell_hotbar_2"));
        // The player bound something of their own to Caps Lock: spell slot 3 stays unbound.
        keys = packDefaults();
        keys.put("key.push_to_talk", "key.keyboard.caps.lock");
        plan = KeyMigrations.plan(spellKeys(), keys, DEBUG);
        assertEquals("key.keyboard.caps.lock is taken by key.push_to_talk", plan.kept().get("keybindings.spell_engine.spell_hotbar_3"));
        assertEquals(7, plan.moves().size());
        // After the plan no key other than the unbound one and the F3 combination has two bindings.
        for (Map<String, String> game : List.of(packDefaults(), keys)) {
            Map<String, String> result = after(KeyMigrations.plan(spellKeys(), game, DEBUG), game);
            Map<String, String> owner = new HashMap<>();
            for (Map.Entry<String, String> e : result.entrySet()) {
                if (e.getValue().equals(KeyMigrations.UNBOUND) || DEBUG.contains(e.getKey())) continue;
                String before = owner.put(e.getValue(), e.getKey());
                boolean wasShared = before != null && game.get(before).equals(game.get(e.getKey()));
                assertTrue(before == null || wasShared, e.getValue() + ": " + before + " and " + e.getKey());
            }
        }
    }

    @Test
    void twoMovesToOneKeyBothStayOut() {
        KeyMigrations.Migration m = new KeyMigrations.Migration("t", List.of(
                new KeyMigrations.Move("a", "key.keyboard.unknown", "key.keyboard.f8"),
                new KeyMigrations.Move("b", "key.keyboard.unknown", "key.keyboard.f8"),
                new KeyMigrations.Move("c", "key.keyboard.unknown", "key.keyboard.f9"),
                new KeyMigrations.Move("gone", "key.keyboard.unknown", "key.keyboard.f7"),
                new KeyMigrations.Move("d", "key.keyboard.f6", KeyMigrations.UNBOUND)));
        Map<String, String> keys = Map.of("a", KeyMigrations.UNBOUND, "b", KeyMigrations.UNBOUND, "c", KeyMigrations.UNBOUND,
                "d", "key.keyboard.f6", "e", KeyMigrations.UNBOUND);
        KeyMigrations.Plan plan = KeyMigrations.plan(m, keys, Set.of());
        assertEquals(List.of("c", "d"), plan.moves().stream().map(KeyMigrations.Move::binding).toList());
        assertEquals("key.keyboard.f8 is taken by b", plan.kept().get("a"));
        assertEquals("key.keyboard.f8 is taken by a", plan.kept().get("b"));
        assertEquals("no such key binding in this game", plan.kept().get("gone"));
    }

    @Test
    void journalKeepsWhatRan(@TempDir Path dir) throws Exception {
        Path j = KeyMigrations.journal(dir);
        assertEquals(Set.of(), KeyMigrations.readJournal(j));
        KeyMigrations.writeJournal(j, List.of("dreamcraft-spell-keys"));
        KeyMigrations.writeJournal(j, List.of("second", "third"));
        assertEquals(List.of("dreamcraft-spell-keys", "second", "third"), List.copyOf(KeyMigrations.readJournal(j)));
        String text = Files.readString(j, StandardCharsets.UTF_8);
        assertEquals(1, text.split("Each runs once", -1).length - 1, text);
        Files.writeString(j, "# comment\n  spaced  # note\n\n", StandardCharsets.UTF_8);
        assertEquals(Set.of("spaced"), KeyMigrations.readJournal(j));
    }
}
