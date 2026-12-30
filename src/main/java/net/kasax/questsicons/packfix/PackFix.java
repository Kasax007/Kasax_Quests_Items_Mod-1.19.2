package net.kasax.questsicons.packfix;

import java.util.List;

/**
 * Fixes for other mods (and for Minecraft itself) that a modpack can switch on in {@code config/questsicons/pack_options.json}
 * ({@code "pack_fixes"}). Every fix is off unless the pack switches it on, and it only does something when the mods it
 * fixes are installed.
 * <p>
 * This class is read while the mixins are set up, before Minecraft has started: it must not use any Minecraft class.
 */
public enum PackFix {
    /** More Axolotl Variants API reads the colour of axolotls saved before it came into the pack as lucy (pink). */
    AXOLOTL_LEGACY_VARIANT("axolotl_legacy_variant", "AxolotlLegacyVariantMixin", "mavapi"),
    /** Decocraft: a sink on a filler block asks itself for its height without end and crashes the server. */
    DECOCRAFT_SINK_LOOP("decocraft_sink_loop", "DecoRestOffsetGuardMixin", "decocraft"),
    /** BetterEnd: a tree next to an already generated chunk can keep End world generation busy for good. */
    BETTEREND_TREE_FUR("betterend_tree_fur", "EndTreeHelperMixin", "betterend"),
    /** Farming for Blockheads with Not Enough Recipe Book: the Market opens empty. */
    FARMING_MARKET_DISPLAYS("farming_market_displays", "MarketDisplaysMixin", "farmingforblockheads", "nerb"),
    /** Minecraft: one broken lang file of any mod stops the whole language (Korean with Chalk 3.2.0): skip that file. */
    LANG_SKIP_BROKEN_FILES("lang_skip_broken_files", "LanguageFileGuardMixin"),
    /** Ledger: one action of a player that never joined (a machine's fake player) stops Ledger from saving anything. */
    LEDGER_FAKE_PLAYERS("ledger_fake_players", "LedgerFakePlayerMixin", "ledger"),
    /** Ledger: closing a container whose item changed after Ledger noted it crashes the server (when the player leaves). */
    LEDGER_CONTAINER_CLOSE("ledger_container_close", "LedgerContainerCloseMixin", "ledger"),
    /** Minecraft: every read of a structure outside the chunks it may change is logged (The Graveyard: 1.4 million lines a day). */
    WORLDGEN_READ_WARNINGS("worldgen_read_warnings", "WorldgenReadWarningsMixin"),
    /** Profet's Veinminer only starts a vein while the player sneaks: gives it a key of its own in the Controls. */
    VEIN_MINER_KEY("vein_miner_key", "VeinMinerKeyMixin", "veinminer"),
    /** Items and blocks whose mod forgot their name show a raw key: the pack writes the names into {@code "missing_names"}. */
    MISSING_NAMES("missing_names", "MissingNamesMixin"),
    /** RFTools: the Builder and the Shield Projector place blocks in other players' claims, the absorbers take blocks there. */
    RFTOOLS_CLAIMS("rftools_claims", List.of("RftoolsBuilderClaimsMixin", "RftoolsShieldClaimsMixin", "RftoolsAbsorberClaimsMixin"),
            "rftoolsbase"),
    /** McJtyLib (RFTools): the list of an inventory's slots is made once for an action. */
    MCJTYLIB_ITEM_VIEWS("mcjtylib_item_views", "McjtyItemViewsMixin", "mcjtylib"),
    /** Minecraft: sending a chunk again (a respawn near home) throws the player out when a mod looks around a jukebox in it. */
    CHUNK_REFRESH_KICK("chunk_refresh_kick", "ChunkRefreshMixin"),
    /** Tech Reborn: every running machine walks through all recipes of the game in every tick (1 to 3 ms each in a big pack). */
    TECHREBORN_RECIPE_LOOKUP("techreborn_recipe_lookup", "RebornRecipeLookupMixin", "techreborn"),
    /** Tech Reborn: a tank does not say that its level has changed, so the new level is not always saved. */
    TECHREBORN_TANK_SAVED("techreborn_tank_saved", List.of("RebornTankMixin", "RebornTankBlocksMixin"), "techreborn"),
    /** QuarryPlus: a very large energy offer (Tech Reborn cables through a Tesseract) overflows and is answered with "-1 taken". */
    QUARRYPLUS_ENERGY_OVERFLOW("quarryplus_energy_overflow", "QuarryEnergyInsertMixin", "quarryplus"),
    /** PlayerAbilityLib (in Essential Commands): its check ends the flight that another mod (RFTools' flight field) allows. */
    FLIGHT_CUT_OFF("flight_cut_off", "KeepFlyingMixin", "playerabilitylib"),
    /** Storage Drawers: the arithmetic of the Balanced Fill Upgrade is only made for drawers of the same size. */
    DRAWER_BALANCE_LOOP("drawer_balance_loop", "DrawerBalanceMixin", "storagedrawers"),
    /** Cucumber: a machine may answer a power source with a negative amount, which every source takes for an error. */
    CUCUMBER_ENERGY_INSERT("cucumber_energy_insert", "CucumberEnergyInsertMixin", "cucumber"),
    /** Cucumber: what is shift-clicked onto a stack in one of its blocks is not saved. */
    CUCUMBER_SLOT_SAVED("cucumber_slot_saved", "CucumberSlotMixin", "cucumber"),
    /** Cucumber: every tool in the game works before the block is gone (Tech Reborn's drill then gets nothing for it). */
    CUCUMBER_TOOL_ORDER("cucumber_tool_order", List.of("CucumberToolOrderMixin", "CucumberBlockBreakMixin"), "cucumber"),
    /** Cucumber: a running machine sends all of its data to every player around it in every tick. */
    CUCUMBER_SYNC_RATE("cucumber_sync_rate", "CucumberSyncMixin", "cucumber"),
    /** Cucumber: slots that hold more than one stack give out more than Minecraft can save, and mislead a comparator. */
    CUCUMBER_BIG_SLOTS("cucumber_big_slots", List.of("CucumberComparatorMixin", "CucumberOneStackMixin", "CucumberBigSlotsMenuMixin",
            "CucumberSlotSizeMixin"), "cucumber"),
    /** Cucumber: a click takes nothing out of the input and fuel slots of a machine. */
    CUCUMBER_TAKE_OUT("cucumber_take_out", "CucumberTakeOutMixin", "cucumber"),
    /** Cucumber: a machine loses everything it holds when one of the items no longer exists (its mod was removed). */
    CUCUMBER_UNKNOWN_ITEMS("cucumber_unknown_items", "CucumberUnknownItemsMixin", "cucumber"),
    /** Mystical Agriculture: the altars only go by what lies on their pedestals now. */
    MYSTICAL_ALTARS("mystical_altars", "MysticalAltarsMixin", "mysticalagriculture"),
    /** Mystical Agriculture: Enchanter, Tinkering Table, Harvester and Experience Capsules give back exactly what is in them. */
    MYSTICAL_DUPLICATES("mystical_duplicates", List.of("MysticalTinkeringTableMixin", "MysticalHarvesterMixin", "CucumberMenuMixin",
            "MysticalEnchanterMenuMixin", "MysticalCapsuleMixin"), "mysticalagriculture"),
    /** Mystical Agriculture: the Harvester and the Tilling and Pathing augments reach into other players' claims. */
    MYSTICAL_CLAIMS("mystical_claims", List.of("MysticalAugmentClaimsMixin", "MysticalHarvesterClaimsMixin"),
            "mysticalagriculture", "openpartiesandclaims"),
    /** Mystical Agriculture: the Enchanter refuses enchantments that go together and allows those that do not; and its prices. */
    MYSTICAL_ENCHANTER("mystical_enchanter", "MysticalEnchanterMixin", "mysticalagriculture"),
    /** Mystical Agriculture: what an armour augment gives begins and ends with wearing the armour. */
    MYSTICAL_AUGMENTS("mystical_augments", List.of("MysticalAugmentsMixin", "MysticalWornArmorMixin"), "mysticalagriculture"),
    /** Mystical Agriculture: with 32 or more Soul Jars in the inventory no souls are collected. */
    MYSTICAL_SOUL_JARS("mystical_soul_jars", "MysticalSoulJarsMixin", "mysticalagriculture"),
    /** Mystical Agriculture: machines that burn lava keep the empty bucket. */
    MYSTICAL_FUEL("mystical_fuel", "MysticalFuelMixin", "mysticalagriculture"),
    /** Mystical Agriculture: the numbers at the Awakening Altar are wrong and invisible, the ghost pedestals are gone with shaders. */
    MYSTICAL_OVERLAY("mystical_overlay", List.of("MysticalOverlayMixin", "MysticalGhostsMixin"), "mysticalagriculture"),
    /** Nameless Trinkets: a dedicated server cannot load one class of the mod, because a method in it is only for the client. */
    NAMELESS_TRINKETS_SERVER("nameless_trinkets_server", "NamelessLunarCrestMixin", "nameless_trinkets"),
    /** Diagonal Windows: connected textures do not connect on a diagonal pane, and it has a frame around every block. */
    DIAGONAL_PANES("diagonal_panes", List.of("DiagonalPanePartsMixin", "DiagonalPaneTurnedMixin", "DiagonalPaneNeighborsMixin"),
            "diagonalwindows");

    private final String id;
    private final List<String> mixins;
    private final List<String> mods;

    PackFix(String id, String mixin, String... mods) {
        this(id, List.of(mixin), mods);
    }

    PackFix(String id, List<String> mixins, String... mods) {
        this.id = id;
        this.mixins = mixins;
        this.mods = List.of(mods);
    }

    /** The key in {@code "pack_fixes"}. */
    public String id() {
        return id;
    }

    /** Simple names of the fix's mixin classes in {@code net.kasax.questsicons.packfix.mixin}. */
    public List<String> mixins() {
        return mixins;
    }

    /** Mod ids that must all be installed for the fix to be applied. */
    public List<String> mods() {
        return mods;
    }

    public static PackFix byId(String id) {
        for (PackFix fix : values()) {
            if (fix.id.equals(id)) return fix;
        }
        return null;
    }

    /** The fix a mixin class belongs to (full or simple class name), or null. */
    public static PackFix byMixin(String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        for (PackFix fix : values()) {
            if (fix.mixins.contains(simple)) return fix;
        }
        return null;
    }
}
