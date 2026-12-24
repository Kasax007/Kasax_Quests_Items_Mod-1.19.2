package net.kasax.questsicons.packfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Pack fix {@code mystical_augments}, part 3: the Ethereal Wings of Nameless Trinkets allow flying at the moment they are put on, and
 * never again. A flight augment that comes off forbids flying altogether, so the wings are asked once more after it.
 * (Quest Icons is built against neither of the mods nor against Trinkets.)
 */
public final class EtherealWings {
    private static final Identifier WINGS = Identifier.fromNamespaceAndPath("nameless_trinkets", "ethereal_wings");
    private static final Predicate<ItemStack> ARE_WINGS = stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(WINGS);

    private EtherealWings() {
    }

    /** Ends the flight of an augment. Wings the player wears then allow flying as if they were put on, and a flight goes on. */
    public static void outlast(Runnable flight, Player player) {
        boolean wasFlying = player.getAbilities().flying;
        flight.run();
        if (player.getAbilities().mayfly || Handles.PUT_ON == null) return;
        try {
            Object worn = Handles.WORN.invoke((LivingEntity) player);
            Object slot = worn == null ? null : ((Optional<?>) Handles.FIND.invoke(worn, ARE_WINGS, true)).orElse(null);
            if (slot == null) return;
            ItemStack wings = ((SlotAccess) slot).get();
            Handles.PUT_ON.invoke(Handles.CALLBACK.invoke(wings), wings, slot, (LivingEntity) player);
        } catch (Error | RuntimeException e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
        if (wasFlying && player.getAbilities().mayfly) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
    }

    /** Looked up once. Null without Trinkets, or when it looks different from what was expected: then the fix does nothing. */
    private static final class Handles {
        /** {@code TrinketsApi.getAttachment(entity)}: what an entity wears. */
        static final MethodHandle WORN;
        /** {@code TrinketAttachment.findFirst(item, onlyWhereItWorks)}: a slot, without those that are only for the looks. */
        static final MethodHandle FIND;
        /** {@code TrinketCallback.getCallback(stack)}: what an accessory does. */
        static final MethodHandle CALLBACK;
        /** {@code TrinketCallback.onEquip(stack, slot, entity)}. */
        static final MethodHandle PUT_ON;

        static {
            MethodHandle worn = null;
            MethodHandle find = null;
            MethodHandle callback = null;
            MethodHandle putOn = null;
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> attachment = Class.forName("eu.pb4.trinkets.api.TrinketAttachment");
                Class<?> does = Class.forName("eu.pb4.trinkets.api.callback.TrinketCallback");
                worn = lookup.findStatic(Class.forName("eu.pb4.trinkets.api.TrinketsApi"), "getAttachment",
                        MethodType.methodType(attachment, LivingEntity.class));
                find = lookup.findVirtual(attachment, "findFirst", MethodType.methodType(Optional.class, Predicate.class, boolean.class));
                callback = lookup.findStatic(does, "getCallback", MethodType.methodType(does, ItemStack.class));
                putOn = lookup.findVirtual(does, "onEquip", MethodType.methodType(void.class, ItemStack.class,
                        Class.forName("eu.pb4.trinkets.api.TrinketSlotAccess"), LivingEntity.class));
            } catch (ReflectiveOperationException e) {
                // no Trinkets, no wings
            }
            WORN = worn;
            FIND = find;
            CALLBACK = callback;
            PUT_ON = putOn;
        }
    }
}
