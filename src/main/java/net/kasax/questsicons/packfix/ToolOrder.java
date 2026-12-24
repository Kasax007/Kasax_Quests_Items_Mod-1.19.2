package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;

/**
 * Pack fix {@code cucumber_tool_order}: when a player breaks a block, the tool comes to its turn after the block is gone, as in
 * Minecraft. Only the tools of Mystical Agriculture and its add-ons keep Cucumber's order.
 * <p>
 * One of these exists for every block that is being broken at the moment: a tool or a vein miner may break more from inside.
 */
public final class ToolOrder {
    /** Everything in the packages of Cucumber's author is made for Cucumber's order. */
    private static final String EARLY = "com.blakebr0.";
    private static final ClassValue<Boolean> NEEDS_THE_BLOCK = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> item) {
            for (Class<?> c = item; c != null; c = c.getSuperclass()) if (c.getName().startsWith(EARLY)) return true;
            return false;
        }
    };
    /** The block that is being broken (server thread only). */
    private static ToolOrder current;

    private final ToolOrder outer;
    private final BlockPos pos;
    private Runnable work;

    private ToolOrder(ToolOrder outer, BlockPos pos) {
        this.outer = outer;
        this.pos = pos;
    }

    /** A player starts to break a block. Every begin needs an {@link #end}. */
    public static ToolOrder begin(BlockPos pos) {
        return current = new ToolOrder(current, pos.immutable());
    }

    /**
     * Keeps the tool's work on a block for later.
     *
     * @param item the class of the tool's item
     * @return false if the work is to be done now: a tool that needs the block, or a block that no player is breaking
     */
    public static boolean later(Class<?> item, BlockPos pos, Runnable work) {
        if (current == null || current.work != null || !current.pos.equals(pos) || NEEDS_THE_BLOCK.get(item)) return false;
        current.work = work;
        return true;
    }

    /** The block is gone (or could not be removed): now the tool does its work, if it was kept. */
    public void blockIsGone() {
        Runnable kept = work;
        work = null;
        current = outer; // what the tool breaks now is a matter of its own
        if (kept != null) kept.run();
    }

    /** Whatever happened: this block is no longer the one that is being broken. */
    public void end() {
        current = outer;
    }
}
