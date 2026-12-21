package net.kasax.questsicons.packfix;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pack fix {@code ledger_container_close}: Ledger's note of what a player put into or took out of a container while its
 * screen is open. Ledger keeps it on the menu ({@code changedStacks}, a HashMap from item and components to the amount)
 * and reads it when the screen closes: for every key it asks the map for the amount again. A key whose item changed after
 * it was noted (a component that changes in place) no longer finds its own entry, Ledger gets null and throws. When the
 * player leaves with such a screen open, that exception reaches the server tick and the whole server crashes
 * (Dreamcraft community server, 20.12. and 21.12.2026).
 */
public final class LedgerContainers {
    /** Name of Ledger's field on the menu. */
    static final String FIELD = "changedStacks";
    /** Name of Ledger's handler that reads the note when a screen closes (merged into the menu as handler$...$name). */
    static final String HANDLER = "ledgerCloseScreenLogChanges";
    /** Our wrapper around the menu's {@code removed}: frames below it are not part of the close. */
    static final String WRAPPER = "questsicons$closeDespiteLedger";

    private static volatile Field field;
    private static volatile boolean unavailable;

    private LedgerContainers() {
    }

    /**
     * Called when a menu closes, before Ledger reads its note: if a key no longer finds its own entry, the note is
     * rebuilt with the keys as they are now, so Ledger finds every amount and logs the change as usual.
     */
    public static void beforeClose(Object menu) {
        Map<Object, Object> changes = changes(menu);
        if (changes == null || changes.isEmpty()) return;
        try {
            int stale = rehash(changes);
            if (stale > 0) PackFixLog.ledgerChangesRebuilt(stale, changes.size());
        } catch (RuntimeException e) {
            PackFixLog.ledgerRebuildFailed(e);
        }
    }

    /**
     * Rebuilds the map when one of its keys no longer finds its own amount (it finds nothing, or the entry of another key
     * that it became equal to). Keys that became equal are put together with their amounts added up; entries without an
     * amount are dropped. Returns how many keys did not find their amount (0: the map is left alone).
     */
    static int rehash(Map<Object, Object> changes) {
        int stale = 0;
        for (Map.Entry<Object, Object> e : changes.entrySet()) {
            if (!Objects.equals(changes.get(e.getKey()), e.getValue())) stale++;
        }
        if (stale == 0) return 0;
        Map<Object, Object> now = new HashMap<>();
        for (Map.Entry<Object, Object> e : changes.entrySet()) {
            if (e.getKey() != null && e.getValue() instanceof Integer amount) {
                now.merge(e.getKey(), amount, (a, b) -> (Integer) a + (Integer) b);
            }
        }
        changes.clear();
        changes.putAll(now);
        return stale;
    }

    /** Whether the exception came out of Ledger's logging of a closed screen (and not from the menu or another mod). */
    public static boolean thrownByLedger(Throwable e) {
        for (StackTraceElement frame : e.getStackTrace()) {
            String method = frame.getMethodName();
            if (method.contains(HANDLER)) return true;
            if (method.contains(WRAPPER)) return false;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> changes(Object menu) {
        if (unavailable) return null;
        Field f = field;
        if (f == null) {
            f = find(menu.getClass());
            if (f == null) {
                unavailable = true;
                PackFixLog.ledgerContainerFixUnavailable();
                return null;
            }
            field = f;
        }
        try {
            return f.get(menu) instanceof Map<?, ?> m ? (Map<Object, Object>) m : null;
        } catch (IllegalAccessException | RuntimeException e) {
            unavailable = true;
            PackFixLog.ledgerContainerFixUnavailable();
            return null;
        }
    }

    private static Field find(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().contains(FIELD) && Map.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return f;
                }
            }
        }
        return null;
    }
}
