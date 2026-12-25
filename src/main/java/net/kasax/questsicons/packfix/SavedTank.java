package net.kasax.questsicons.packfix;

import net.minecraft.world.level.block.entity.BlockEntity;

/** A tank that tells its block when its content has changed (pack fix {@code techreborn_tank_saved}). */
public interface SavedTank {
    /** The block the tank belongs to: it is saved with what is in the tank. */
    void questsicons$setBlock(BlockEntity block);
}
