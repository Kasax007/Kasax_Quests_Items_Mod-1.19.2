package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.PackFixLog;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack fix {@code betterend_tree_fur} (only with BetterEnd, see PackFix): keeps a BetterEnd tree from stopping world
 * generation for good. Moved here from Beach Craft 3.4.13.
 * <p>
 * After a Lucernia or Tenanea tree (or a bush) is placed, BetterEnd's {@code EndTreeHelper.pruneUnsupportedFur}
 * removes fur blocks that hang in the air and repeats the whole pass until a pass removes nothing. Its
 * {@code dropIfUnsupported} reports every attempt as a removal. Minecraft 26.3 silently refuses writes into a
 * neighbouring chunk that is already fully generated. That happens when a chunk next to it is generated a second time,
 * for example because a mod did not save the partly generated chunk. The loose fur block then stays, every pass
 * "removes" it again, and the world generation thread never finishes: the chunks around it never load and the server
 * cannot stop.
 * <p>
 * Fix: a removal only counts when the block is really gone, so the loop ends.
 */
@Pseudo
@Mixin(targets = "org.betterx.betterend.world.features.trees.EndTreeHelper", remap = false)
public abstract class EndTreeHelperMixin {
    @Inject(method = "dropIfUnsupported", at = @At("RETURN"), cancellable = true, remap = false)
    private static void questsicons$onlyCountRealRemovals(CallbackInfoReturnable<Boolean> cir,
                                                          @Local(argsOnly = true) WorldGenLevel level,
                                                          @Local(argsOnly = true) BlockPos pos) {
        if (cir.getReturnValueZ() && !level.getBlockState(pos).isAir()) {
            cir.setReturnValue(false);
            PackFixLog.betterEndFurSkipped(pos);
        }
    }
}
