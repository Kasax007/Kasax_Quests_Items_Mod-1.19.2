package net.kasax.questsicons.packfix;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.function.Consumer;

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

    /** Puts items into a slot of an item list, also when players may not. A slot that holds something else stays as it is. */
    public static void insert(Object list, int slot, ItemVariant item, int amount, TransactionContext transaction) {
        if (Handles.INSERT == null) return;
        try {
            Handles.INSERT.invoke(list, slot, item, amount, transaction, true);
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    /** Takes items out of a slot of an item list, also when pipes may not. Answers how many. */
    public static int extract(Object list, int slot, ItemVariant item, int amount, TransactionContext transaction) {
        if (Handles.EXTRACT == null || !Handles.EXTRACT.type().parameterType(0).isInstance(list)) return 0;
        try {
            return (int) Handles.EXTRACT.invoke(list, slot, item, amount, transaction, true);
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    /** Is this item what the counted ingredient of a recipe asks for? (However many there are.) */
    public static boolean fits(Object countedIngredient, ItemStack stack) {
        if (Handles.INGREDIENT == null) return false;
        try {
            return ((Ingredient) Handles.INGREDIENT.invoke(countedIngredient)).test(stack);
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    /** How many items the counted ingredient of a recipe asks for. */
    public static int count(Object countedIngredient, int otherwise) {
        if (Handles.COUNT == null) return otherwise;
        try {
            return (int) Handles.COUNT.invoke(countedIngredient);
        } catch (Throwable e) {
            throw unchecked(e);
        }
    }

    /**
     * The places of a machine as they are saved. One that cannot be read is empty, so the others stay what and where they are. If only
     * a part of an item cannot be read (an enchantment of a removed mod), the rest of the item stays, as in Minecraft's own chests.
     */
    public static Codec<List<ItemStack>> everyPlace(Codec<ItemStack> item) {
        return everyPlace(item, text -> PackFixes.LOGGER.warn("An item in a machine cannot be read, or not all of it: {}", text));
    }

    static Codec<List<ItemStack>> everyPlace(Codec<ItemStack> item, Consumer<String> problem) {
        return item.promotePartial(problem).orElse(ItemStack.EMPTY).listOf();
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
        /** {@code CItemStacksHandler.insert(slot, item, amount, transaction, always)}. */
        static final MethodHandle INSERT;
        /** {@code CItemStacksHandler.extract(slot, item, amount, transaction, always)}. */
        static final MethodHandle EXTRACT;
        /** {@code SizedIngredient.ingredient()}: the ingredient without its count. */
        static final MethodHandle INGREDIENT;
        /** {@code SizedIngredient.count()}. */
        static final MethodHandle COUNT;

        static {
            MethodHandle stacks = null;
            MethodHandle list = null;
            MethodHandle changed = null;
            MethodHandle insert = null;
            MethodHandle extract = null;
            MethodHandle ingredient = null;
            MethodHandle count = null;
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
            try {
                insert = MethodHandles.publicLookup().findVirtual(find("inventory.CItemStacksHandler"), "insert",
                        MethodType.methodType(int.class, int.class, ItemVariant.class, int.class, TransactionContext.class, boolean.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("mystical_fuel", e);
            }
            try {
                extract = MethodHandles.publicLookup().findVirtual(find("inventory.CItemStacksHandler"), "extract",
                        MethodType.methodType(int.class, int.class, ItemVariant.class, int.class, TransactionContext.class, boolean.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("cucumber_take_out", e);
            }
            try {
                ingredient = MethodHandles.publicLookup().findVirtual(find("crafting.ingredient.SizedIngredient"), "ingredient",
                        MethodType.methodType(Ingredient.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("mystical_enchanter", e);
            }
            try {
                count = MethodHandles.publicLookup().findVirtual(find("crafting.ingredient.SizedIngredient"), "count",
                        MethodType.methodType(int.class));
            } catch (ReflectiveOperationException e) {
                doesNotFit("mystical_overlay", e);
            }
            STACKS = stacks;
            LIST = list;
            CHANGED = changed;
            INSERT = insert;
            EXTRACT = extract;
            INGREDIENT = ingredient;
            COUNT = count;
        }

        private static Class<?> find(String name) throws ClassNotFoundException {
            return Class.forName("com.blakebr0.cucumber." + name, false, Cucumber.class.getClassLoader());
        }

        private static void doesNotFit(String fix, ReflectiveOperationException e) {
            PackFixes.LOGGER.warn("Pack fix {} does not fit this version of Cucumber and does nothing: {}", fix, e.toString());
        }
    }
}
