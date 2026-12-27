package net.kasax.questsicons.packfix;

/** Counts the ticks of the server, for fixes that keep something for the rest of a tick and no longer. */
public final class TickClock {
    private static volatile int now;

    private TickClock() {
    }

    /** The number of the running tick. */
    public static int now() {
        return now;
    }

    /** Called once at the end of every tick. */
    public static void tick() {
        now++;
    }
}
