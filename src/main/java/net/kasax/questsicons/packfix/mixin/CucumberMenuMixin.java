package net.kasax.questsicons.packfix.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack fix {@code mystical_duplicates}, part 3 (only with Mystical Agriculture): a screen belongs to its block, as Minecraft's own
 * screens do.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.container.BaseContainerMenu", remap = false)
public abstract class CucumberMenuMixin {
    /** The block the screen belongs to: another one at the same place is not it. */
    @Unique
    private BlockEntity questsicons$block;
    @Unique
    private boolean questsicons$known;

    @Shadow(remap = false)
    public abstract BlockPos getBlockPos();

    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true, remap = false)
    private void questsicons$asLongAsItsBlockStands(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || player.level().isClientSide()) return;
        BlockEntity here = player.level().getBlockEntity(getBlockPos());
        if (!questsicons$known) {
            questsicons$known = true;
            questsicons$block = here;
        }
        if (here == null || here != questsicons$block) cir.setReturnValue(false);
    }
}
