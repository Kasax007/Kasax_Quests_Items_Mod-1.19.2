package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.RftoolsClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code rftools_claims} (only with RFTools, see PackFix), part 1: the RFTools Builder no longer places blocks in
 * other players' claims.
 * <p>
 * The Builder asks the claim mods before it digs a block, but not before it places one: with a shape card it fills any
 * claim up to 260 blocks away, and so do liquids, copied and moved blocks and the preview blocks (tested with Open Parties
 * and Claims 0.34.1: 25 of 25 blocks placed in a server claim, 0 of 25 dug).
 * <p>
 * Fix: a place where the owner of the Builder may not build counts as occupied. The Builder skips it and keeps the item.
 */
@Pseudo
@Mixin(targets = "mcjty.rftoolsbuilder.modules.builder.blocks.BuilderTileEntity")
public abstract class RftoolsBuilderClaimsMixin {
    /** Shape cards (blocks and liquids) and the copy mode. */
    @WrapOperation(method = {"buildBlock", "placeLiquidBlock", "copyBlock"}, at = @At(value = "INVOKE",
            target = "Lmcjty/rftoolsbuilder/modules/builder/blocks/BuilderTileEntity;isEmptyOrReplacable(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean questsicons$askToPlace(Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) && RftoolsClaims.mayChange(this, level, pos);
    }

    /** The move mode: the first look is at the place the block moves to. */
    @WrapOperation(method = "moveBlock", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lmcjty/rftoolsbuilder/modules/builder/blocks/BuilderTileEntity;isEmpty(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean questsicons$askToMove(BlockState state, Block block, Operation<Boolean> original,
                                          @Local(argsOnly = true, ordinal = 1) Level destLevel, @Local(argsOnly = true, ordinal = 1) BlockPos destPos) {
        return original.call(state, block) && RftoolsClaims.mayChange(this, destLevel, destPos);
    }

    /** The preview ("support") blocks. */
    @WrapOperation(method = {"makeSupportBlocks", "makeSupportBlocksShaped"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean questsicons$askToPreview(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        return RftoolsClaims.mayChange(this, level, pos) && original.call(level, pos, state, flags);
    }
}
