package net.kasax.questsicons.packfix;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Pack fix {@code chunk_refresh_kick}: Minecraft walks through the block entities of a chunk and tells each that it is
 * removed. A jukebox then stops its song, and Cooking for Blockheads looks at the blocks around it for a cow jar or a
 * chicken sink. Looking up a block entity that has already been told takes it out of the very list Minecraft is walking
 * through: an exception while the client reads the chunk, and the player is thrown out ("Network Protocol Error").
 * It happens when the server sends a chunk the client still has, for example after a respawn near home.
 */
public final class BlockEntityClearing {
    /** New block entities can turn up while the old ones are told; more rounds than this are not needed. */
    private static final int ROUNDS = 4;

    private BlockEntityClearing() {
    }

    /** Tells everything in the live collection that it is removed; the collection may change meanwhile. */
    public static <T> void removeAll(Collection<T> live, Predicate<T> isRemoved, Consumer<T> remove) {
        for (int round = 0; round < ROUNDS; round++) {
            boolean told = false;
            for (T one : new ArrayList<>(live)) {
                if (isRemoved.test(one)) continue;
                remove.accept(one);
                told = true;
            }
            if (!told) return;
        }
    }
}
