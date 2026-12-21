package net.kasax.questsicons.packfix;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Pack fix {@code worldgen_read_warnings}: since 26.1 Minecraft logs an error for every read of a structure or feature
 * outside the chunks it may change ("Detected unsafe terrain read during worldgen ..."). The read itself goes on as
 * before; only the line is written. The overrun villages of The Graveyard read a little too far for every block they
 * check, and the Dreamcraft community server wrote 1.47 million such lines (447 MB) in 13 hours, which makes the log
 * useless and too big for the host's panel.
 * <p>
 * With the fix, the first {@link #LOGGED} lines of each kind (step and what is being generated) are logged as before, then
 * the lines are only counted, with a count line at 1,000, 10,000, 100,000 and so on.
 */
public final class WorldgenWarnings {
    static final int LOGGED = 3;
    /** More kinds than this are counted together (the kinds name structures and features, so there are few). */
    static final int MAX_KINDS = 512;
    static final String OTHER = "other structures and features";
    private static final ConcurrentHashMap<String, AtomicLong> COUNTS = new ConcurrentHashMap<>();

    private WorldgenWarnings() {
    }

    /** Whether Minecraft may log this warning; counts it either way. */
    public static boolean shouldLog(String warning) {
        String kind = kind(warning);
        AtomicLong n = COUNTS.get(kind);
        if (n == null) {
            if (COUNTS.size() >= MAX_KINDS) kind = OTHER;
            n = COUNTS.computeIfAbsent(kind, k -> new AtomicLong());
        }
        long count = n.incrementAndGet();
        if (count == LOGGED + 1) PackFixLog.worldgenReadsCounted(kind);
        else if (PackFixLog.isMilestone(count)) PackFixLog.worldgenReads(kind, count);
        return count <= LOGGED;
    }

    /** The kind of a warning: the part after "), step: " (the step and what is being generated). */
    static String kind(String warning) {
        int i = warning.indexOf("), step: ");
        return i < 0 ? warning : warning.substring(i + "), step: ".length());
    }

    /** How often this kind was seen (tests). */
    static long count(String kind) {
        AtomicLong n = COUNTS.get(kind);
        return n == null ? 0 : n.get();
    }

    /** Forgets all counts (tests). */
    static void reset() {
        COUNTS.clear();
    }
}
