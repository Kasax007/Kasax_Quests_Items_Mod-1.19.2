package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.kasax.questsicons.packfix.RftoolsClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code rftools_claims}, part 2: the RFTools Shield Projector leaves out the blocks of its shield that would stand
 * where its owner may not build (shields reach 128 blocks and never asked the claim mods).
 */
@Pseudo
@Mixin(targets = "mcjty.rftoolsbuilder.modules.shield.blocks.ShieldProjectorTileEntity")
public abstract class RftoolsShieldClaimsMixin {
    @WrapOperation(method = "updateShieldBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean questsicons$askToShield(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        return RftoolsClaims.mayChange(this, level, pos) && original.call(level, pos, state, flags);
    }
}
