package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Log lines of the pack fixes while the game runs (only loaded once a fix steps in). */
public final class PackFixLog {
    private static final int LOGGED = 3;
    private static final AtomicInteger FUR_SKIPPED = new AtomicInteger();

    private PackFixLog() {
    }

    /** betterend_tree_fur: a BetterEnd tree could not remove an unsupported fur block; logged the first few times only. */
    public static void betterEndFurSkipped(BlockPos pos) {
        int n = FUR_SKIPPED.incrementAndGet();
        if (n <= LOGGED) {
            PackFixes.LOGGER.info("Pack fix betterend_tree_fur: a BetterEnd tree could not remove a loose fur block at {} {} {} (chunk {} {} is already fully generated), "
                    + "skipped it so world generation can go on{}", pos.getX(), pos.getY(), pos.getZ(), pos.getX() >> 4, pos.getZ() >> 4,
                    n == LOGGED ? " (further cases are not logged)" : "");
        }
    }

    /** How often betterend_tree_fur stepped in since the game started (for tests). */
    public static int betterEndFurSkips() {
        return FUR_SKIPPED.get();
    }

    /** lang_skip_broken_files: a pack's lang file could not be read; the other translations of the language load. */
    public static void brokenLanguageFile(String languageCode, String packId, RuntimeException e) {
        PackFixes.LOGGER.warn("Pack fix lang_skip_broken_files: skipped the broken lang/{}.json of {} ({}); the other "
                + "translations of the language load, this mod's texts fall back to English", languageCode, packId, e.toString());
    }

    /** ledger_fake_players: Ledger did not know the player of an action; its row was added with a name. */
    public static void ledgerPlayerAdded(UUID playerId, String name) {
        PackFixes.LOGGER.info("Pack fix ledger_fake_players: Ledger did not know the player {} ({}), likely a fake player of a "
                + "machine; added it so Ledger can save its actions", name, playerId);
    }

    /** ledger_fake_players: adding the row failed; Ledger goes on as without the fix. */
    public static void ledgerPlayerNotAdded(UUID playerId, String name, Throwable e) {
        PackFixes.LOGGER.warn("Pack fix ledger_fake_players: could not add the player {} ({}) to Ledger: {}", name, playerId, e.toString());
    }

    /** ledger_fake_players: this Ledger has no insertOrUpdatePlayer; the fix stays out of the way (logged once). */
    public static void ledgerFixUnavailable(Exception e) {
        PackFixes.LOGGER.warn("Pack fix ledger_fake_players does not fit this Ledger version and does nothing: {}", e.toString());
    }

    private static final AtomicInteger LEDGER_REBUILT = new AtomicInteger();
    private static final AtomicInteger LEDGER_CLOSE_FAILED = new AtomicInteger();

    /** ledger_container_close: Ledger's note of a container was rebuilt before Ledger read it. */
    public static void ledgerChangesRebuilt(int stale, int keys) {
        int n = LEDGER_REBUILT.incrementAndGet();
        if (n <= LOGGED || isMilestone(n)) {
            PackFixes.LOGGER.info("Pack fix ledger_container_close: an item in a closed container had changed after Ledger noted it "
                    + "({} of {} entries); rebuilt Ledger's note so it logs the change and the close cannot crash the server "
                    + "({} time{} since the start)", stale, keys, n, n == 1 ? "" : "s");
        }
    }

    /** ledger_container_close: rebuilding the note failed; Ledger reads it as it is (the close is still guarded). */
    public static void ledgerRebuildFailed(RuntimeException e) {
        PackFixes.LOGGER.warn("Pack fix ledger_container_close: could not rebuild Ledger's note of a container: {}", e.toString());
    }

    /** ledger_container_close: Ledger's logging of a closed container threw; the container closed normally. */
    public static void ledgerCloseFailed(RuntimeException e) {
        int n = LEDGER_CLOSE_FAILED.incrementAndGet();
        if (n == 1) {
            PackFixes.LOGGER.warn("Pack fix ledger_container_close: Ledger could not log a closed container; the container "
                    + "closed normally and the server keeps running", e);
        } else if (n <= LOGGED || isMilestone(n)) {
            PackFixes.LOGGER.warn("Pack fix ledger_container_close: Ledger could not log a closed container ({}); closed it "
                    + "normally ({} times since the start)", e.toString(), n);
        }
    }

    /** ledger_container_close: this Ledger has no note on the menu; the guard around the close still works (logged once). */
    public static void ledgerContainerFixUnavailable() {
        PackFixes.LOGGER.warn("Pack fix ledger_container_close: found no note of Ledger on the menus (field {}); only the "
                + "guard around closing a container is active", LedgerContainers.FIELD);
    }

    /** worldgen_read_warnings: from now on the warnings of this kind are counted, not logged. */
    public static void worldgenReadsCounted(String kind) {
        PackFixes.LOGGER.info("Pack fix worldgen_read_warnings: more unsafe terrain reads during worldgen ({}) are counted "
                + "instead of logged one by one; world generation is unchanged", kind);
    }

    /** worldgen_read_warnings: how many warnings of this kind there were so far. */
    public static void worldgenReads(String kind, long count) {
        PackFixes.LOGGER.info("Pack fix worldgen_read_warnings: {} unsafe terrain reads during worldgen so far ({})", count, kind);
    }

    /** 1,000, 10,000, 100,000 and so on: when a counted message gets a line in the log. */
    public static boolean isMilestone(long n) {
        if (n < 1000) return false;
        while (n % 10 == 0) n /= 10;
        return n == 1;
    }

    /** farming_market_displays rebuilt the Market's displays. */
    public static void marketDisplaysKept(int displays, int recipes) {
        PackFixes.LOGGER.info("Pack fix farming_market_displays: kept {} Market offers ({} recipes) that Not Enough Recipe Book leaves out",
                displays, recipes);
    }

    private static final AtomicInteger RFTOOLS_CLAIMED = new AtomicInteger();
    private static final AtomicInteger RFTOOLS_OWNER = new AtomicInteger();

    /** rftools_claims: a machine left out a block because its owner may not build there. */
    public static void rftoolsClaimed(BlockPos machine, BlockPos pos) {
        int n = RFTOOLS_CLAIMED.incrementAndGet();
        if (n <= LOGGED) {
            PackFixes.LOGGER.info("Pack fix rftools_claims: an RFTools machine at {} left out the block at {} (its owner may not build "
                    + "there){}", machine == null ? "?" : machine.toShortString(), pos.toShortString(),
                    n == LOGGED ? " (further cases are not logged)" : "");
        }
    }

    /** rftools_claims: the machine does not tell its owner; it then counts as nobody's machine (logged once). */
    public static void rftoolsOwnerUnknown(Throwable e) {
        if (RFTOOLS_OWNER.incrementAndGet() == 1) {
            PackFixes.LOGGER.warn("Pack fix rftools_claims: could not read the owner of an RFTools machine ({}); it may only "
                    + "change blocks where everybody may", String.valueOf(e));
        }
    }
}
