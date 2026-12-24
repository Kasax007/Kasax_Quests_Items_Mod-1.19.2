package net.kasax.questsicons.packfix;

/**
 * Pack fix {@code mystical_augments}: what an armour augment gave, together with the player it was given to.
 * <p>
 * Minecraft makes a new object for the same player now and then. Mystical Agriculture finds its notes by the player's name, and a
 * note is only good for the object it was made for.
 */
public record AugmentBonus(Object player, Runnable takeAway) implements Runnable {
    @Override
    public void run() {
        takeAway.run();
    }

    /** Whether a note was made for an earlier object of this player. */
    public static boolean isOutdated(Runnable note, Object player) {
        return note instanceof AugmentBonus bonus && bonus.player != player;
    }
}
