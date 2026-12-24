package net.kasax.questsicons.packfix;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

/**
 * Pack fix {@code drawer_balance_loop}: the arithmetic behind the Balanced Fill Upgrade of Storage Drawers, for drawers of
 * different size. (Quest Icons is not built against Storage Drawers, so a drawer is just an object here.)
 */
public final class DrawerBalance {
    private DrawerBalance() {
    }

    /**
     * Balances the drawers if they are of different size.
     *
     * @param listed the drawers Storage Drawers is about to balance: the same item in all of them, all with the upgrade
     * @return what is left for Storage Drawers: the drawers if they are of the same size (it gets those right), else none
     */
    public static List<?> balance(List<?> listed) {
        if (Drawer.TYPE == null || !listed.stream().allMatch(Drawer.TYPE::isInstance)) return listed;
        // Every drawer once: two controllers in one network both name it. And without creative vending, which never runs out.
        List<?> drawers = listed.stream().distinct().filter(d -> Drawer.count(d) != Integer.MAX_VALUE).toList();
        if (drawers.size() < 2) return drawers;
        int[] count = new int[drawers.size()];
        int[] room = new int[count.length];
        long total = 0;
        boolean sameSize = true;
        for (int i = 0; i < count.length; i++) {
            count[i] = Drawer.count(drawers.get(i));
            // Not simply the capacity: in a compacting drawer, loose nuggets take the place of an ingot.
            room[i] = Math.clamp((long) count[i] + Drawer.free(drawers.get(i)), 0, Integer.MAX_VALUE);
            total += count[i];
            sameSize &= room[i] == room[0];
        }
        if (sameSize && total <= Math.min((long) room[0] * room.length, Integer.MAX_VALUE)) return drawers;
        int[] amount = spread(total, room);
        if (amount == null) return List.of(); // more items than room (sizes made smaller in the config): nothing moves
        // The drawers above their share give, then the others get just that. Always by the numbers of the moment: a block beside a
        // drawer may react to a change at once and put items in or take some out itself, and that must not lose or multiply anything.
        long moving = 0;
        for (int i = 0; i < amount.length; i++) {
            int out = Drawer.count(drawers.get(i)) - amount[i];
            if (out <= 0) continue;
            Drawer.move(drawers.get(i), -out);
            moving += out;
        }
        for (int i = 0; i < amount.length; i++) {
            moving -= put(drawers.get(i), Math.min(moving, (long) amount[i] - Drawer.count(drawers.get(i))));
        }
        for (Object drawer : drawers) moving -= put(drawer, moving); // nothing is left here, unless such a block was at work
        return List.of();
    }

    /** Puts items into the drawer, but no more than fit in. Returns how many. */
    private static int put(Object drawer, long items) {
        int in = (int) Math.min(items, Drawer.free(drawer));
        if (in <= 0) return 0;
        Drawer.move(drawer, in);
        return in;
    }

    /**
     * How many of {@code total} items each drawer gets: as even as the sizes allow, like water that rises in vessels of different
     * height. What is left over goes one by one into the first drawers that still have room. Null: more items than room.
     */
    static int[] spread(long total, int[] room) {
        int highest = 0;
        for (int r : room) highest = Math.max(highest, r);
        if (total < 0 || filledTo(highest, room) < total) return null;
        // the highest level that the items reach in every drawer (or the drawer is full)
        int level = 0;
        for (int step = Integer.highestOneBit(highest); step > 0; step >>= 1) {
            if (level + (long) step <= highest && filledTo(level + step, room) <= total) level += step;
        }
        long left = total - filledTo(level, room);
        int[] amount = new int[room.length];
        for (int i = 0; i < room.length; i++) {
            amount[i] = Math.min(room[i], level);
            if (left > 0 && room[i] > level) {
                amount[i]++;
                left--;
            }
        }
        return amount;
    }

    /** The items it takes to fill every drawer up to this level. */
    private static long filledTo(int level, int[] room) {
        long sum = 0;
        for (int r : room) sum += Math.min(r, level);
        return sum;
    }

    /** What is needed of Storage Drawers' {@code IDrawer}, looked up once when the first drawers are balanced. */
    private static final class Drawer {
        /** Null when this Storage Drawers has other drawers than expected: then the fix leaves everything to it. */
        static final Class<?> TYPE;
        private static final MethodHandle COUNT;
        private static final MethodHandle FREE;
        private static final MethodHandle MOVE;

        static {
            Class<?> type = null;
            MethodHandle count = null;
            MethodHandle free = null;
            MethodHandle move = null;
            try {
                type = Class.forName("com.jaquadro.minecraft.storagedrawers.api.storage.IDrawer", false, DrawerBalance.class.getClassLoader());
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                count = lookup.findVirtual(type, "getStoredItemCount", MethodType.methodType(int.class));
                free = lookup.findVirtual(type, "getRemainingCapacity", MethodType.methodType(int.class));
                move = lookup.findVirtual(type, "adjustStoredItemCount", MethodType.methodType(int.class, int.class));
            } catch (ReflectiveOperationException e) {
                PackFixes.LOGGER.warn("Pack fix drawer_balance_loop does not fit this version of Storage Drawers and does nothing: {}", e.toString());
                type = null;
            }
            TYPE = type;
            COUNT = count;
            FREE = free;
            MOVE = move;
        }

        /** The items in the drawer. */
        static int count(Object drawer) {
            try {
                return (int) COUNT.invoke(drawer);
            } catch (Throwable e) {
                throw unchecked(e);
            }
        }

        /** How many more fit in; less than zero if the drawer holds more than it should. */
        static int free(Object drawer) {
            try {
                return (int) FREE.invoke(drawer);
            } catch (Throwable e) {
                throw unchecked(e);
            }
        }

        /** Puts items in, or takes them out (a number below zero). */
        static void move(Object drawer, int items) {
            try {
                MOVE.invoke(drawer, items);
            } catch (Throwable e) {
                throw unchecked(e);
            }
        }

        private static RuntimeException unchecked(Throwable e) {
            if (e instanceof Error error) throw error;
            return e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
        }
    }
}
