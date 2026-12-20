package net.kasax.questsicons.packfix;

import net.minecraft.server.players.NameAndId;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Helper of pack fix {@code ledger_fake_players} (see {@code mixin/LedgerFakePlayerMixin}): adds a player Ledger does not
 * know yet to its {@code players} table, with a name. Only used while Ledger saves a batch, on Ledger's database thread.
 * <p>
 * Ledger's classes are reached by reflection, so Quest Icons needs no Ledger (or Exposed) at build time.
 */
public final class LedgerPlayers {
    /** Longest name Ledger's {@code players.player_name} column takes ({@code varchar(16)}; Exposed checks the length). */
    public static final int NAME_LENGTH = 16;
    private static final ThreadLocal<NameAndId> NOTED = new ThreadLocal<>();
    private static volatile Method insertOrUpdatePlayer;
    private static volatile boolean unavailable;

    private LedgerPlayers() {
    }

    /** The batch insert is about to look up the player of this profile. */
    public static void note(NameAndId profile) {
        NOTED.set(profile);
    }

    /** The profile noted for this player id, or null; forgets it either way. */
    public static NameAndId take(UUID playerId) {
        NameAndId profile = NOTED.get();
        NOTED.remove();
        return profile != null && playerId.equals(profile.id()) ? profile : null;
    }

    /**
     * Adds the player with Ledger's own {@code DatabaseManager.insertOrUpdatePlayer(Transaction, UUID, String)}, which also
     * fills Ledger's caches. Ledger then finds the row and saves the action under this name. When that fails, Ledger goes on
     * as without the fix.
     */
    public static void add(Object databaseManager, UUID playerId, String profileName) {
        if (unavailable) {
            return;
        }
        String name = rowName(profileName, playerId);
        Method insert;
        try {
            insert = insertMethod(databaseManager.getClass());
        } catch (ReflectiveOperationException | RuntimeException e) {
            unavailable = true; // another Ledger version: log once, then stay out of the way
            PackFixLog.ledgerFixUnavailable(e);
            return;
        }
        try {
            insert.invoke(databaseManager, currentTransaction(databaseManager.getClass().getClassLoader()), playerId, name);
            PackFixLog.ledgerPlayerAdded(playerId, name);
        } catch (InvocationTargetException e) {
            PackFixLog.ledgerPlayerNotAdded(playerId, name, e.getCause() != null ? e.getCause() : e);
        } catch (ReflectiveOperationException | RuntimeException e) {
            PackFixLog.ledgerPlayerNotAdded(playerId, name, e);
        }
    }

    /**
     * The name of the new row: the profile's name, cut to {@value #NAME_LENGTH} characters; a missing or blank name becomes
     * {@code fake-} and the start of the UUID.
     */
    public static String rowName(String profileName, UUID playerId) {
        String name = profileName == null ? "" : profileName.strip();
        if (name.isEmpty()) {
            name = "fake-" + playerId.toString().substring(0, 8);
        }
        return name.length() > NAME_LENGTH ? name.substring(0, NAME_LENGTH) : name;
    }

    private static Method insertMethod(Class<?> databaseManager) throws NoSuchMethodException {
        Method found = insertOrUpdatePlayer;
        if (found != null) {
            return found;
        }
        for (Method m : databaseManager.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getName().equals("insertOrUpdatePlayer") && p.length == 3 && p[1] == UUID.class && p[2] == String.class) {
                m.setAccessible(true);
                insertOrUpdatePlayer = m;
                return m;
            }
        }
        throw new NoSuchMethodException(databaseManager.getName() + ".insertOrUpdatePlayer(Transaction, UUID, String)");
    }

    /** Exposed's current transaction (the batch insert runs in one); Ledger 1.3.25 does not use it, so null is fine too. */
    private static Object currentTransaction(ClassLoader loader) {
        try {
            Class<?> manager = Class.forName("org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager", false, loader);
            Object companion = manager.getField("Companion").get(null);
            return companion.getClass().getMethod("currentOrNull").invoke(companion);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }
}
