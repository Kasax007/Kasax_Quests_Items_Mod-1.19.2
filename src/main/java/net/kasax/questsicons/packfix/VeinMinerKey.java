package net.kasax.questsicons.packfix;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side of the pack fix {@code vein_miner_key}: who holds the vein miner key right now. The client sends every
 * press and release (QuestNet.VeinKey); a player whose client has no such key simply never appears here.
 */
public final class VeinMinerKey {
    private static final Set<UUID> HELD = ConcurrentHashMap.newKeySet();

    private VeinMinerKey() {
    }

    public static void set(UUID player, boolean down) {
        if (down) HELD.add(player);
        else HELD.remove(player);
    }

    /** Whether a block the player breaks now starts a vein: sneaking still does, like without the key. */
    public static boolean starts(boolean sneaking, UUID player) {
        return sneaking || HELD.contains(player);
    }

    /** The server stopped (a singleplayer world was left). */
    public static void reset() {
        HELD.clear();
    }
}
