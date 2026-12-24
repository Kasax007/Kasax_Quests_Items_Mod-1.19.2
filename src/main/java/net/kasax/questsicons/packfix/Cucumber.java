package net.kasax.questsicons.packfix;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * What the pack fixes for Mystical Agriculture need of the item lists of its library Cucumber. (Quest Icons is not built against
 * Cucumber, so a list is just an object here.)
 */
public final class Cucumber {
    private Cucumber() {
    }

    /** Takes everything out of an item list. */
    public static void clear(Object list) {
        if (Handles.STACKS == null) return;
        try {
            ((NonNullList<?>) Handles.STACKS.invoke(list)).clear();
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    /** Tells the item list behind a slot that the stack in the slot has changed. */
    public static void slotChanged(Slot slot) {
        if (Handles.CHANGED == null) return;
        try {
            Handles.CHANGED.invoke(Handles.LIST.invoke(slot), slot.getContainerSlot(), slot.getItem());
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    private static RuntimeException unchecked(Throwable e) {
        if (e instanceof Error error) throw error;
        return e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
    }

    /** Looked up once. Null when this Cucumber looks different from what was expected: then the fix does nothing. */
    private static final class Handles {
        /** {@code CItemStacksHandler.getStacks()}: the stacks themselves, not a copy. */
        static final MethodHandle STACKS;
        /** {@code ResourceHandlerSlot.getHandler()}: the item list behind a slot. */
        static final MethodHandle LIST;
        /** {@code ItemStacksResourceHandler.onContentsChanged(slot, stack)}: what the list tells its block after a change. */
        static final MethodHandle CHANGED;

        static {
            MethodHandle stacks = null;
            MethodHandle list = null;
            MethodHandle changed = null;
            try {
                stacks = MethodHandles.publicLookup().findVirtual(find("inventory.CItemStacksHandler"), "getStacks",
                        MethodType.methodType(NonNullList.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("mystical_altars", e);
            }
            try {
                Class<?> lists = find("inventory.ItemStacksResourceHandler");
                list = MethodHandles.publicLookup().findVirtual(find("inventory.slot.ResourceHandlerSlot"), "getHandler", MethodType.methodType(lists));
                changed = MethodHandles.privateLookupIn(lists, MethodHandles.lookup()).findVirtual(lists, "onContentsChanged",
                        MethodType.methodType(void.class, int.class, ItemStack.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("cucumber_slot_saved", e);
            }
            STACKS = stacks;
            LIST = list;
            CHANGED = changed;
        }

        private static Class<?> find(String name) throws ClassNotFoundException {
            return Class.forName("com.blakebr0.cucumber." + name, false, Cucumber.class.getClassLoader());
        }

        private static void doesNotFit(String fix, ReflectiveOperationException e) {
            PackFixes.LOGGER.warn("Pack fix {} does not fit this version of Cucumber and does nothing: {}", fix, e.toString());
        }
    }
}
