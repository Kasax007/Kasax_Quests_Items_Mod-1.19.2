package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.kasax.questsicons.packfix.WorldgenWarnings;
import net.minecraft.server.level.WorldGenRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code worldgen_read_warnings} (see WorldgenWarnings): the warning about a read outside the chunks a
 * structure may change is logged the first few times for each structure, then counted. World generation is unchanged.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldgenReadWarningsMixin {
    @WrapOperation(method = "warnIfReadOutsideWriteZone", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Util;logAndPauseIfInIde(Ljava/lang/String;)V"))
    private void questsicons$countInsteadOfLogging(String warning, Operation<Void> original) {
        if (WorldgenWarnings.shouldLog(warning)) original.call(warning);
    }
}
