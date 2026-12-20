package net.kasax.questsicons.packfix;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.server.players.NameAndId;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The switches of the pack fixes: what a pack writes into pack_options.json and which mixins that applies. */
class PackFixesTest {
    private static final String ALL_ON = "{\"pack_fixes\": {\"axolotl_legacy_variant\": true, \"decocraft_sink_loop\": true,"
            + " \"betterend_tree_fur\": true, \"farming_market_displays\": true, \"lang_skip_broken_files\": true,"
            + " \"ledger_fake_players\": true}}";

    @Test
    void everyFixIsOffUnlessThePackSwitchesItOn() {
        assertTrue(PackFixes.parse("{}").isEmpty());
        assertTrue(PackFixes.parse("{\"upgraded_iron_chests_tidy\": \"off_by_default\"}").isEmpty());
        assertTrue(PackFixes.parse("{\"pack_fixes\": {}}").isEmpty());
        assertEquals(EnumSet.of(PackFix.AXOLOTL_LEGACY_VARIANT),
                PackFixes.parse("{\"pack_fixes\": {\"axolotl_legacy_variant\": true, \"decocraft_sink_loop\": false}}"));
        assertEquals(EnumSet.allOf(PackFix.class), PackFixes.parse(ALL_ON));
    }

    @Test
    void unknownNamesAndValuesSwitchNothingOn() {
        assertTrue(PackFixes.parse("{\"pack_fixes\": {\"axolotl\": true, \"decocraft_sink_loop\": \"yes\", \"betterend_tree_fur\": 1,"
                + " \"farming_market_displays\": null, \"_comment\": \"x\"}}").isEmpty());
        assertTrue(PackFixes.parse("{\"pack_fixes\": true}").isEmpty());
        assertTrue(PackFixes.parse("{\"pack_fixes\": [\"axolotl_legacy_variant\"]}").isEmpty());
        assertEquals(EnumSet.of(PackFix.BETTEREND_TREE_FUR),
                PackFixes.parse("{\"pack_fixes\": {\"_comment\": \"x\", \"betterend_tree_fur\": true, \"something\": true}}"));
    }

    @Test
    void aBrokenOrMissingFileSwitchesNothingOn() throws Exception {
        assertThrows(JsonParseException.class, () -> PackFixes.parse("{ not json"));
        assertThrows(IllegalStateException.class, () -> PackFixes.parse("[1, 2]"));
        Path dir = Files.createTempDirectory("qi-pack-fixes");
        assertTrue(PackFixes.load(dir.resolve("missing.json")).isEmpty());
        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "{ not json");
        assertTrue(PackFixes.load(broken).isEmpty());
        Path good = dir.resolve("pack_options.json");
        Files.writeString(good, "{\n  \"upgraded_iron_chests_tidy\": \"off_by_default\",\n  \"pack_fixes\": {\"decocraft_sink_loop\": true}\n}\n");
        assertEquals(EnumSet.of(PackFix.DECOCRAFT_SINK_LOOP), PackFixes.load(good));
    }

    @Test
    void aFixIsOnlyAppliedWhenAllItsModsAreInstalled() {
        Path file = Path.of("pack_options.json");
        Set<String> mods = Set.of("mavapi", "farmingforblockheads", "betterend");
        assertEquals(EnumSet.of(PackFix.AXOLOTL_LEGACY_VARIANT, PackFix.BETTEREND_TREE_FUR, PackFix.LANG_SKIP_BROKEN_FILES),
                PackFixes.active(EnumSet.allOf(PackFix.class), mods::contains, file)); // the Market fix also needs nerb
        assertEquals(EnumSet.allOf(PackFix.class), PackFixes.active(EnumSet.allOf(PackFix.class), m -> true, file));
        // a fix for Minecraft itself needs no mod
        assertEquals(EnumSet.of(PackFix.LANG_SKIP_BROKEN_FILES), PackFixes.active(EnumSet.of(PackFix.LANG_SKIP_BROKEN_FILES), m -> false, file));
        assertTrue(PackFixes.active(EnumSet.noneOf(PackFix.class), m -> true, file).isEmpty());
        // the Ledger fix only with Ledger
        assertEquals(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS),
                PackFixes.active(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS), Set.of("ledger")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS), mods::contains, file).isEmpty());
    }

    @Test
    void ledgerRowsGetANameThatFitsTheColumn() {
        UUID id = UUID.fromString("41c82c87-7afb-4024-ba57-13d2c99cae77");
        assertEquals("[Minecraft]", LedgerPlayers.rowName("[Minecraft]", id));
        assertEquals("[QI Test Machine", LedgerPlayers.rowName("[QI Test Machine Long]", id)); // varchar(16)
        assertEquals(LedgerPlayers.NAME_LENGTH, LedgerPlayers.rowName("x".repeat(40), id).length());
        assertEquals("Steve", LedgerPlayers.rowName("  Steve ", id));
        assertEquals("fake-41c82c87", LedgerPlayers.rowName("", id));
        assertEquals("fake-41c82c87", LedgerPlayers.rowName(null, id));
        assertEquals("fake-41c82c87", LedgerPlayers.rowName("   ", id));
    }

    @Test
    void ledgerOnlyAddsTheNotedProfileOfThatPlayer() {
        UUID machine = UUID.fromString("41c82c87-7afb-4024-ba57-13d2c99cae77");
        UUID other = UUID.fromString("00000000-0000-0000-0000-000000000001");
        NameAndId profile = new NameAndId(machine, "[Minecraft]");
        LedgerPlayers.note(profile);
        assertNull(LedgerPlayers.take(other)); // another player's lookup: not this profile ...
        assertNull(LedgerPlayers.take(machine)); // ... and the note is gone
        LedgerPlayers.note(profile);
        assertEquals(profile, LedgerPlayers.take(machine));
        assertNull(LedgerPlayers.take(machine));
        LedgerPlayers.note(null); // an action without a player
        assertNull(LedgerPlayers.take(machine));
    }

    @Test
    void everyMixinOfTheConfigBelongsToOneFix() throws Exception {
        JsonElement config;
        try (InputStream in = PackFixesTest.class.getResourceAsStream("/questsicons.packfixes.mixins.json")) {
            assertNotNull(in, "questsicons.packfixes.mixins.json");
            config = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals("net.kasax.questsicons.packfix.PackFixesPlugin", config.getAsJsonObject().get("plugin").getAsString());
        Set<PackFix> seen = new HashSet<>();
        List<JsonElement> mixins = new ArrayList<>();
        config.getAsJsonObject().getAsJsonArray("mixins").forEach(mixins::add);
        config.getAsJsonObject().getAsJsonArray("client").forEach(mixins::add);
        for (JsonElement mixin : mixins) {
            PackFix fix = PackFix.byMixin("net.kasax.questsicons.packfix.mixin." + mixin.getAsString());
            assertNotNull(fix, mixin.getAsString());
            assertTrue(seen.add(fix), "two mixins for " + fix.id());
        }
        assertEquals(EnumSet.allOf(PackFix.class), seen);
        assertNull(PackFix.byMixin("net.kasax.questsicons.packfix.mixin.Unknown"));
        for (PackFix fix : PackFix.values()) {
            assertEquals(fix, PackFix.byId(fix.id()));
        }
    }
}
