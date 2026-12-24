package net.kasax.questsicons.packfix;

import net.minecraft.world.entity.ExperienceOrb;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.Map;

/**
 * The mod Clumps joins experience orbs and keeps a list of what a joined orb is made of: points, and how many orbs had as many. This
 * list says what a player gets. (Quest Icons is not built against Clumps, and a pack need not have it.)
 */
public final class ClumpedOrbs {
    private ClumpedOrbs() {
    }

    /** Another mod has taken points out of an orb: Clumps' list then is worth what the orb is worth. */
    @SuppressWarnings("unchecked")
    public static void settle(ExperienceOrb orb) {
        if (Handles.SET == null || !Handles.ORB.isInstance(orb)) return;
        try {
            Map<Integer, Integer> parts = (Map<Integer, Integer>) Handles.GET.invoke((Object) orb);
            Map<Integer, Integer> settled = worth(parts, orb.getValue());
            if (settled != parts) Handles.SET.invoke((Object) orb, settled);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** The same list when it is worth this many points, otherwise a new one that is. */
    static Map<Integer, Integer> worth(Map<Integer, Integer> parts, int points) {
        long sum = 0;
        for (Map.Entry<Integer, Integer> part : parts.entrySet()) sum += (long) part.getKey() * part.getValue();
        return sum == points ? parts : new HashMap<>(Map.of(points, 1));
    }

    /** Looked up once. Null without Clumps, or when this Clumps looks different from what was expected. */
    private static final class Handles {
        static final Class<?> ORB;
        static final MethodHandle GET;
        static final MethodHandle SET;

        static {
            Class<?> orb = null;
            MethodHandle get = null;
            MethodHandle set = null;
            try {
                orb = Class.forName("com.blamejared.clumps.helper.IClumpedOrb", false, ClumpedOrbs.class.getClassLoader());
                get = MethodHandles.publicLookup().findVirtual(orb, "clumps$getClumpedMap", MethodType.methodType(Map.class));
                set = MethodHandles.publicLookup().findVirtual(orb, "clumps$setClumpedMap", MethodType.methodType(void.class, Map.class));
            } catch (ClassNotFoundException e) {
                // no Clumps: an orb is worth its points
            } catch (ReflectiveOperationException e) {
                PackFixes.LOGGER.warn("Pack fix mystical_duplicates does not fit this version of Clumps: {}", e.toString());
            }
            ORB = orb;
            GET = get;
            SET = set;
        }
    }
}
