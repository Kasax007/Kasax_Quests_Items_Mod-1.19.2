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
            + " \"ledger_fake_players\": true, \"ledger_container_close\": true, \"worldgen_read_warnings\": true,"
            + " \"vein_miner_key\": true, \"missing_names\": true, \"rftools_claims\": true, \"chunk_refresh_kick\": true,"
            + " \"techreborn_recipe_lookup\": true, \"quarryplus_energy_overflow\": true, \"flight_cut_off\": true,"
            + " \"drawer_balance_loop\": true, \"cucumber_energy_insert\": true, \"cucumber_slot_saved\": true,"
            + " \"cucumber_tool_order\": true, \"mystical_altars\": true, \"mystical_duplicates\": true,"
            + " \"mystical_claims\": true, \"mystical_enchanter\": true, \"cucumber_sync_rate\": true,"
            + " \"cucumber_big_slots\": true, \"cucumber_take_out\": true, \"cucumber_unknown_items\": true, \"mystical_soul_jars\": true,"
            + " \"mystical_augments\": true, \"mystical_overlay\": true, \"mystical_fuel\": true, \"nameless_trinkets_server\": true,"
            + " \"techreborn_tank_saved\": true, \"mcjtylib_item_views\": true, \"diagonal_panes\": true}}";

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
    void missingNamesAreOnlyFilledInWhereATextIsMissing() {
        java.util.Map<String, String> names = MissingNames.parse("{\"missing_names\": {\"_comment\": \"x\", \"item.a.b\": \"Frame\","
                + " \"item.a.c\": \"Tool\", \"item.a.d\": 1, \"item.a.e\": null, \"item.a.f\": \" \"}}");
        assertEquals(java.util.Map.of("item.a.b", "Frame", "item.a.c", "Tool"), names);
        java.util.Map<String, String> texts = new java.util.HashMap<>(java.util.Map.of("item.a.c", "Werkzeug", "block.a.b", "Rahmen"));
        assertEquals(1, MissingNames.fill(names, texts));
        assertEquals(java.util.Map.of("item.a.b", "Frame", "item.a.c", "Werkzeug", "block.a.b", "Rahmen"), texts);
        assertEquals(0, MissingNames.fill(names, texts));
        assertTrue(MissingNames.parse("{}").isEmpty());
        assertTrue(MissingNames.parse("{\"missing_names\": [\"item.a.b\"]}").isEmpty());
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
        assertEquals(EnumSet.of(PackFix.AXOLOTL_LEGACY_VARIANT, PackFix.BETTEREND_TREE_FUR, PackFix.LANG_SKIP_BROKEN_FILES,
                        PackFix.WORLDGEN_READ_WARNINGS, PackFix.MISSING_NAMES, PackFix.CHUNK_REFRESH_KICK),
                PackFixes.active(EnumSet.allOf(PackFix.class), mods::contains, file)); // the Market fix also needs nerb
        assertEquals(EnumSet.allOf(PackFix.class), PackFixes.active(EnumSet.allOf(PackFix.class), m -> true, file));
        // a fix for Minecraft itself needs no mod
        assertEquals(EnumSet.of(PackFix.LANG_SKIP_BROKEN_FILES), PackFixes.active(EnumSet.of(PackFix.LANG_SKIP_BROKEN_FILES), m -> false, file));
        assertTrue(PackFixes.active(EnumSet.noneOf(PackFix.class), m -> true, file).isEmpty());
        // the Ledger fix only with Ledger
        assertEquals(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS),
                PackFixes.active(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS), Set.of("ledger")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.LEDGER_FAKE_PLAYERS), mods::contains, file).isEmpty());
        assertEquals(EnumSet.of(PackFix.LEDGER_CONTAINER_CLOSE),
                PackFixes.active(EnumSet.of(PackFix.LEDGER_CONTAINER_CLOSE), Set.of("ledger")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.LEDGER_CONTAINER_CLOSE), mods::contains, file).isEmpty());
    }

    @Test
    void clearingAChunkSurvivesABlockEntityThatLooksAtItsNeighbours() {
        // like Minecraft: a lookup takes a block entity out of the map once it has been told that it is removed
        java.util.Map<Integer, String> map = new java.util.HashMap<>();
        for (int i = 0; i < 40; i++) map.put(i, i == 20 ? "jukebox" : "chest " + i);
        Set<String> removed = new HashSet<>();
        List<String> told = new ArrayList<>();
        java.util.function.Consumer<String> remove = one -> {
            removed.add(one);
            told.add(one);
            if (one.equals("jukebox")) for (int i = 0; i < 40; i++) if (removed.contains(map.get(i))) map.remove(i);
        };
        java.util.Map<Integer, String> plain = new java.util.HashMap<>(map);
        assertThrows(java.util.ConcurrentModificationException.class, () -> plain.values().forEach(one -> {
            removed.add(one);
            if (one.equals("jukebox")) plain.values().removeIf(removed::contains);
        }), "what happens without the fix");
        removed.clear();
        BlockEntityClearing.removeAll(map.values(), removed::contains, remove);
        assertEquals(40, told.size(), "every one is told once");
        assertEquals(40, new HashSet<>(told).size());
        // one that comes in while the others are told is told too
        map.clear();
        removed.clear();
        told.clear();
        map.put(1, "a");
        map.put(2, "b");
        BlockEntityClearing.removeAll(map.values(), removed::contains, one -> {
            removed.add(one);
            told.add(one);
            if (one.equals("a")) map.put(3, "new");
        });
        assertTrue(told.contains("new"));
        assertEquals(3, told.size());
    }

    @Test
    void theRecipeLookupIsOnlyChangedWithTechReborn() {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.TECHREBORN_RECIPE_LOOKUP),
                PackFixes.active(EnumSet.of(PackFix.TECHREBORN_RECIPE_LOOKUP), Set.of("techreborn")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.TECHREBORN_RECIPE_LOOKUP), Set.of("energizedpower")::contains, file).isEmpty());
    }

    @Test
    void theTanksAreOnlyChangedWithTechReborn() {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.TECHREBORN_TANK_SAVED),
                PackFixes.active(EnumSet.of(PackFix.TECHREBORN_TANK_SAVED), Set.of("techreborn")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.TECHREBORN_TANK_SAVED), Set.of("tesseract")::contains, file).isEmpty());
        assertEquals(PackFix.TECHREBORN_TANK_SAVED, PackFix.byMixin("net.kasax.questsicons.packfix.mixin.RebornTankMixin"));
        assertEquals(PackFix.TECHREBORN_TANK_SAVED, PackFix.byMixin("net.kasax.questsicons.packfix.mixin.RebornTankBlocksMixin"));
    }

    @Test
    void theQuarryIsOnlyChangedWithQuarryPlus() {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.QUARRYPLUS_ENERGY_OVERFLOW),
                PackFixes.active(EnumSet.of(PackFix.QUARRYPLUS_ENERGY_OVERFLOW), Set.of("quarryplus")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.QUARRYPLUS_ENERGY_OVERFLOW), Set.of("tesseract")::contains, file).isEmpty());
    }

    @Test
    void theTrinketIsOnlyChangedOnADedicatedServerWithItsMod() throws Exception {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.NAMELESS_TRINKETS_SERVER),
                PackFixes.active(EnumSet.of(PackFix.NAMELESS_TRINKETS_SERVER), Set.of("nameless_trinkets")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.NAMELESS_TRINKETS_SERVER), Set.of("trinkets")::contains, file).isEmpty());
        try (InputStream in = PackFixesTest.class.getResourceAsStream("/questsicons.packfixes.mixins.json")) {
            var config = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            // the client keeps the method: the item's tooltip needs it
            assertEquals(PackFix.NAMELESS_TRINKETS_SERVER.mixins(),
                    config.getAsJsonArray("server").asList().stream().map(JsonElement::getAsString).toList());
        }
    }

    @Test
    void drawersAreOnlyChangedWithStorageDrawers() {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.DRAWER_BALANCE_LOOP),
                PackFixes.active(EnumSet.of(PackFix.DRAWER_BALANCE_LOOP), Set.of("storagedrawers")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.DRAWER_BALANCE_LOOP), Set.of("quarryplus")::contains, file).isEmpty());
    }

    @Test
    void mysticalAgricultureIsOnlyChangedWhereItIsInstalled() {
        Path file = Path.of("pack_options.json");
        Set<PackFix> cucumber = EnumSet.of(PackFix.CUCUMBER_ENERGY_INSERT, PackFix.CUCUMBER_SLOT_SAVED, PackFix.CUCUMBER_TOOL_ORDER,
                PackFix.CUCUMBER_SYNC_RATE);
        Set<PackFix> mystical = EnumSet.of(PackFix.MYSTICAL_ALTARS, PackFix.MYSTICAL_DUPLICATES, PackFix.MYSTICAL_ENCHANTER,
                PackFix.MYSTICAL_AUGMENTS, PackFix.MYSTICAL_FUEL, PackFix.MYSTICAL_OVERLAY);
        Set<PackFix> all = EnumSet.of(PackFix.MYSTICAL_CLAIMS);
        all.addAll(cucumber);
        all.addAll(mystical);
        assertEquals(all, PackFixes.active(all, Set.of("cucumber", "mysticalagriculture", "openpartiesandclaims")::contains, file));
        assertEquals(cucumber, PackFixes.active(all, Set.of("cucumber")::contains, file));
        assertTrue(!PackFixes.active(all, Set.of("cucumber", "mysticalagriculture")::contains, file).contains(PackFix.MYSTICAL_CLAIMS),
                "the claims are only asked where there are claims");
        assertTrue(PackFixes.active(all, Set.of("techreborn", "openpartiesandclaims")::contains, file).isEmpty());
    }

    @Test
    void theVeinMinerKeyIsOnlyThereWithTheVeinMiner() {
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.VEIN_MINER_KEY),
                PackFixes.active(EnumSet.of(PackFix.VEIN_MINER_KEY), Set.of("veinminer")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.VEIN_MINER_KEY), Set.of("fallingtree")::contains, file).isEmpty());
        assertTrue(!PackFixes.isInForce(PackFix.VEIN_MINER_KEY), "off until the mixin plugin has read the pack's switches");
        PackFixes.setInForce(EnumSet.of(PackFix.VEIN_MINER_KEY));
        assertTrue(PackFixes.isInForce(PackFix.VEIN_MINER_KEY));
        assertTrue(!PackFixes.isInForce(PackFix.LEDGER_FAKE_PLAYERS));
        PackFixes.setInForce(EnumSet.noneOf(PackFix.class));
    }

    @Test
    void aVeinStartsWhileSneakingOrWhileTheKeyIsHeld() {
        UUID a = UUID.fromString("00000000-0000-0000-0000-00000000000a");
        UUID b = UUID.fromString("00000000-0000-0000-0000-00000000000b");
        VeinMinerKey.reset();
        assertTrue(VeinMinerKey.starts(true, a), "sneaking works as before");
        assertTrue(!VeinMinerKey.starts(false, a));
        VeinMinerKey.set(a, true);
        VeinMinerKey.set(a, true); // told twice
        assertTrue(VeinMinerKey.starts(false, a));
        assertTrue(!VeinMinerKey.starts(false, b), "only for the player who holds it");
        VeinMinerKey.set(a, false);
        assertTrue(!VeinMinerKey.starts(false, a));
        VeinMinerKey.set(b, false); // released without a press (left the server)
        assertTrue(!VeinMinerKey.starts(false, b));
        VeinMinerKey.set(b, true);
        VeinMinerKey.reset();
        assertTrue(!VeinMinerKey.starts(false, b));
    }

    /** A key whose hash follows a value that changes in place, like an item component changed after Ledger noted it. */
    static final class Changing {
        int value;

        Changing(int value) {
            this.value = value;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Changing c && c.value == value;
        }

        @Override
        public int hashCode() {
            return Integer.hashCode(value);
        }
    }

    @Test
    void ledgersNoteIsRebuiltWhenAKeyChangedAfterItWasNoted() {
        java.util.Map<Object, Object> note = new java.util.HashMap<>();
        Changing paper = new Changing(1);
        Changing stone = new Changing(50);
        note.put(paper, 3);
        note.put(stone, -2);
        assertEquals(0, LedgerContainers.rehash(note), "nothing changed: the note is left alone");
        paper.value = 2; // the item changed in place
        assertNull(note.get(paper), "the bug: Ledger's lookup of its own key gives null (and Ledger throws)");
        assertEquals(1, LedgerContainers.rehash(note));
        assertEquals(3, note.get(paper), "after the rebuild every key finds its amount");
        assertEquals(-2, note.get(stone));
        assertEquals(2, note.size());
        for (Object key : note.keySet()) assertNotNull(note.get(key));

        Changing other = new Changing(7);
        note.put(other, 5);
        other.value = 2; // now equal to paper: the amounts are added up
        assertEquals(1, LedgerContainers.rehash(note));
        assertEquals(8, note.get(new Changing(2)));
        assertEquals(2, note.size());
    }

    @Test
    void onlyExceptionsOutOfLedgersCloseLoggingAreCaught() {
        RuntimeException ledger = new NullPointerException("Map.get returned null");
        ledger.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("net.minecraft.world.inventory.AbstractContainerMenu", "handler$cpd000$ledger$ledgerCloseScreenLogChanges", "x", 1),
                new StackTraceElement("net.minecraft.world.inventory.AbstractContainerMenu", "removed", "x", 2),
                new StackTraceElement("net.minecraft.world.inventory.AbstractContainerMenu", "wrapMethod$questsicons$closeDespiteLedger", "x", 3)});
        assertTrue(LedgerContainers.thrownByLedger(ledger));
        RuntimeException menu = new IllegalStateException("from the menu itself");
        menu.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("net.minecraft.world.inventory.ChestMenu", "removed", "x", 1),
                new StackTraceElement("net.minecraft.world.inventory.AbstractContainerMenu", "wrapMethod$questsicons$closeDespiteLedger", "x", 2),
                new StackTraceElement("net.minecraft.world.inventory.AbstractContainerMenu", "handler$cpd000$ledger$ledgerCloseScreenLogChanges", "x", 3)});
        assertTrue(!LedgerContainers.thrownByLedger(menu), "a Ledger frame below our wrapper does not count");
    }

    @Test
    void worldgenWarningsAreLoggedThreeTimesPerKindThenCounted() {
        WorldgenWarnings.reset();
        String village = "Detected unsafe terrain read during worldgen: reading from chunk [610, -469] while generating chunk [611, -467] "
                + "(distance: 2, write radius: 1), step: minecraft:features, currently generating: ResourceKey[minecraft:worldgen/structure / graveyard:overrun_plains_village]";
        String kind = "minecraft:features, currently generating: ResourceKey[minecraft:worldgen/structure / graveyard:overrun_plains_village]";
        assertEquals(kind, WorldgenWarnings.kind(village));
        int logged = 0;
        for (int i = 0; i < 2500; i++) {
            if (WorldgenWarnings.shouldLog(village.replace("610", Integer.toString(600 + i % 20)))) logged++;
        }
        assertEquals(3, logged);
        assertEquals(2500, WorldgenWarnings.count(kind));
        String other = village.replace("overrun_plains_village", "overrun_snowy_village");
        assertTrue(WorldgenWarnings.shouldLog(other), "another structure gets its own first lines");
        assertTrue(PackFixLog.isMilestone(1000) && PackFixLog.isMilestone(100000));
        assertTrue(!PackFixLog.isMilestone(999) && !PackFixLog.isMilestone(2000) && !PackFixLog.isMilestone(10));
        WorldgenWarnings.reset();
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

    /** Stands in for an RFTools machine: only the method the fix asks for. */
    public static class Machine {
        private final UUID owner;

        Machine(UUID owner) {
            this.owner = owner;
        }

        public UUID getOwnerUUID() {
            return owner;
        }
    }

    @Test
    void anRftoolsMachineActsForItsOwner() {
        UUID owner = UUID.fromString("00000000-0000-0000-0000-00000000000c");
        assertEquals(owner, RftoolsClaims.owner(new Machine(owner)));
        assertEquals(RftoolsClaims.nobody(), RftoolsClaims.owner(new Machine(null)), "placed by a command: nobody's machine");
        assertEquals(RftoolsClaims.nobody(), RftoolsClaims.owner("not a machine"));
        Path file = Path.of("pack_options.json");
        assertEquals(EnumSet.of(PackFix.RFTOOLS_CLAIMS),
                PackFixes.active(EnumSet.of(PackFix.RFTOOLS_CLAIMS), Set.of("rftoolsbase", "rftoolsbuilder")::contains, file));
        assertTrue(PackFixes.active(EnumSet.of(PackFix.RFTOOLS_CLAIMS), Set.of("openpartiesandclaims")::contains, file).isEmpty());
        assertEquals(3, PackFix.RFTOOLS_CLAIMS.mixins().size());
    }

    @Test
    void everyMixinOfTheConfigBelongsToOneFix() throws Exception {
        JsonElement config;
        try (InputStream in = PackFixesTest.class.getResourceAsStream("/questsicons.packfixes.mixins.json")) {
            assertNotNull(in, "questsicons.packfixes.mixins.json");
            config = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertEquals("net.kasax.questsicons.packfix.PackFixesPlugin", config.getAsJsonObject().get("plugin").getAsString());
        Set<String> seen = new HashSet<>();
        List<JsonElement> mixins = new ArrayList<>();
        config.getAsJsonObject().getAsJsonArray("mixins").forEach(mixins::add);
        config.getAsJsonObject().getAsJsonArray("client").forEach(mixins::add);
        config.getAsJsonObject().getAsJsonArray("server").forEach(mixins::add);
        for (JsonElement mixin : mixins) {
            PackFix fix = PackFix.byMixin("net.kasax.questsicons.packfix.mixin." + mixin.getAsString());
            assertNotNull(fix, mixin.getAsString());
            assertTrue(seen.add(mixin.getAsString()), "listed twice: " + mixin.getAsString());
        }
        Set<String> all = new HashSet<>();
        for (PackFix fix : PackFix.values()) {
            assertTrue(!fix.mixins().isEmpty(), fix.id());
            for (String mixin : fix.mixins()) assertTrue(all.add(mixin), "two fixes use " + mixin);
        }
        assertEquals(all, seen);
        assertNull(PackFix.byMixin("net.kasax.questsicons.packfix.mixin.Unknown"));
        for (PackFix fix : PackFix.values()) {
            assertEquals(fix, PackFix.byId(fix.id()));
        }
    }
}
