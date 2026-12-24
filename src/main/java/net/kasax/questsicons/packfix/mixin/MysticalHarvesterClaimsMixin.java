package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.MysticalClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_claims}, part 2 (only with Mystical Agriculture and Open Parties and Claims): the Harvester leaves the crops of
 * other claims alone. With the best upgrade it reaches 15 blocks, and it asked nobody.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.tileentity.HarvesterTileEntity", remap = false)
public abstract class MysticalHarvesterClaimsMixin {
    /** The block the Harvester looks at next: a crop it may not take looks like air to it. */
    @WrapOperation(method = "tick", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState questsicons$askForTheCrop(Level level, BlockPos crop, Operation<BlockState> original,
            @Local(argsOnly = true) BlockPos harvester) {
        BlockState state = original.call(level, crop);
        return state.getBlock() instanceof CropBlock && !MysticalClaims.mayHarvest(level, harvester, crop) ? Blocks.AIR.defaultBlockState() : state;
    }
}
