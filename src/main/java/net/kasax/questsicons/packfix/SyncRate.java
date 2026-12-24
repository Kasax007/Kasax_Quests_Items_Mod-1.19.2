package net.kasax.questsicons.packfix;

/** Pack fix {@code cucumber_sync_rate}: when a block may tell the players around it again what is in it. */
public final class SyncRate {
    /** Ticks from one message to the next while a block changes all the time. */
    public static final int TICKS = 10;
    /** The "last message" of a block that has not sent one yet. */
    public static final long NEVER = Long.MIN_VALUE / 2;

    private SyncRate() {
    }

    /** After a pause a change is told at once; only the ones that follow it wait. */
    public static boolean due(long last, long now) {
        return now < last || now - last >= TICKS;
    }
}
