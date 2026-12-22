package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.kasax.questsicons.packfix.RftoolsClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Pack fix {@code rftools_claims}, part 3 (only with RFTools Dimensions): the Block Absorber and the Fluid Absorber eat their
 * way from block to block and never asked the claim mods. Now they stop where their owner may not build.
 */
@Pseudo
@Mixin(targets = {"mcjty.rftoolsdim.modules.essences.blocks.BlockAbsorberTileEntity",
        "mcjty.rftoolsdim.modules.essences.blocks.FluidAbsorberTileEntity"})
public abstract class RftoolsAbsorberClaimsMixin {
    @WrapMethod(method = "blockMatches")
    private boolean questsicons$askToAbsorb(BlockPos pos, Operation<Boolean> original) {
        return original.call(pos) && RftoolsClaims.mayChange(this, ((BlockEntity) (Object) this).getLevel(), pos);
    }
}
