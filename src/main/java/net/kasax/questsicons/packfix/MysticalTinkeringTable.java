package net.kasax.questsicons.packfix;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Pack fix {@code mystical_duplicates}: what a Tinkering Table of Mystical Agriculture drops when it is broken. */
public final class MysticalTinkeringTable {
    private static final String TABLE = "com.blakebr0.mysticalagriculture.tileentity.TinkeringTableTileEntity";
    private static final int TOOL = 0;
    private static final int LAST_AUGMENT = 2;

    private MysticalTinkeringTable() {
    }

    /** Whether an augment in the table only shows what the tool has built in at this place (0 or 1). */
    @FunctionalInterface
    interface BuiltIn<T> {
        boolean test(T tool, T augment, int place);
    }

    /** The items to drop: for a Tinkering Table without the augments that are built into the tool in it, which keeps them. */
    public static NonNullList<ItemStack> drops(Object block, NonNullList<ItemStack> items) {
        return block.getClass().getName().equals(TABLE) ? withoutBuiltIn(items, Augments::builtIn) : items;
    }

    static <T> NonNullList<T> withoutBuiltIn(NonNullList<T> items, BuiltIn<T> builtIn) {
        NonNullList<T> drops = NonNullList.create();
        for (int slot = 0; slot < items.size(); slot++) {
            boolean shown = slot > TOOL && slot <= LAST_AUGMENT && builtIn.test(items.get(TOOL), items.get(slot), slot - 1);
            if (!shown) drops.add(items.get(slot));
        }
        return drops;
    }

    /** Quest Icons is not built against Mystical Agriculture, so its methods are looked up once. */
    private static final class Augments {
        /** {@code IAugmentProvider}: the items that are augments. */
        static final Class<?> PROVIDER;
        /** {@code IAugmentProvider.getAugment()} */
        static final MethodHandle OF_ITEM;
        /** {@code AugmentUtils.getAugment(tool, place)}: what is built into a tool, or null. */
        static final MethodHandle IN_TOOL;

        static {
            Class<?> provider = null;
            MethodHandle ofItem = null;
            MethodHandle inTool = null;
            try {
                Class<?> augment = find("tinkering.Augment");
                provider = find("tinkering.IAugmentProvider");
                ofItem = MethodHandles.publicLookup().findVirtual(provider, "getAugment", MethodType.methodType(augment));
                inTool = MethodHandles.publicLookup().findStatic(find("util.AugmentUtils"), "getAugment",
                        MethodType.methodType(augment, ItemStack.class, int.class));
            } catch (ReflectiveOperationException e) {
                PackFixes.LOGGER.warn("Pack fix mystical_duplicates does not fit this version of Mystical Agriculture's Tinkering Table: {}", e.toString());
            }
            PROVIDER = provider;
            OF_ITEM = ofItem;
            IN_TOOL = inTool;
        }

        static boolean builtIn(ItemStack tool, ItemStack item, int place) {
            if (IN_TOOL == null || !PROVIDER.isInstance(item.getItem())) return false;
            try {
                Object augment = IN_TOOL.invoke(tool, place);
                return augment != null && augment == OF_ITEM.invoke(item.getItem());
            } catch (Throwable e) {
                if (e instanceof Error error) throw error;
                throw e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
            }
        }

        private static Class<?> find(String name) throws ClassNotFoundException {
            return Class.forName("com.blakebr0.mysticalagriculture.api." + name, false, MysticalTinkeringTable.class.getClassLoader());
        }
    }
}
