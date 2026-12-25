package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.SavedTank;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

/**
 * Pack fix {@code techreborn_tank_saved} (only with Tech Reborn), the tank: a changed level is saved.
 * <p>
 * Minecraft only saves a part of the world in which something has said that it changed. A tank of Tech Reborn says so to nobody
 * when a pipe or a Tesseract changes its level. Fabric calls {@code onFinalCommit()} once at the end of every such change; the
 * tank has no such method of its own (one that a later version brings along stays as it is).
 */
@Pseudo
@Mixin(targets = "reborncore.common.util.Tank", remap = false)
public abstract class RebornTankMixin implements SavedTank {
    @Unique
    private BlockEntity questsicons$block;

    @Override
    public void questsicons$setBlock(BlockEntity block) {
        questsicons$block = block;
    }

    @Unique
    protected void onFinalCommit() {
        if (questsicons$block != null) questsicons$block.setChanged();
    }
}
