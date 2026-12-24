package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.SyncRate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack fix {@code cucumber_sync_rate} (only with Cucumber, the library of Mystical Agriculture): a running machine does not send
 * all of its data to every player within 64 blocks in every tick.
 * <p>
 * The machines and altars ask at the end of each tick whether something has changed, and energy or progress changes in every tick.
 * An open machine screen does not need these messages (it has its own), they are for what the block shows in the world. A block
 * that has to wait stays marked as changed, so its last state always goes out.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.tileentity.BaseTileEntity", remap = false)
public abstract class CucumberSyncMixin {
    @Shadow(remap = false)
    private boolean isChanged;
    @Unique
    private long questsicons$told = SyncRate.NEVER;

    @Inject(method = "dispatchIfChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void questsicons$notInEveryTick(CallbackInfo ci) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (!isChanged || level == null) return;
        long now = level.getGameTime();
        if (SyncRate.due(questsicons$told, now)) questsicons$told = now;
        else ci.cancel();
    }
}
