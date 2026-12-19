package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;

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

    /** farming_market_displays rebuilt the Market's displays. */
    public static void marketDisplaysKept(int displays, int recipes) {
        PackFixes.LOGGER.info("Pack fix farming_market_displays: kept {} Market offers ({} recipes) that Not Enough Recipe Book leaves out",
                displays, recipes);
    }
}
