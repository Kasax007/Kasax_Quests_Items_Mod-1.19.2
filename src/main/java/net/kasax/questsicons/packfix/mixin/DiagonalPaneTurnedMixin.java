package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.PaneModels;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/** Pack fix {@code diagonal_panes} (only with Diagonal Windows, on the client), the turned parts: they tell what they were made from. */
@Pseudo
@Mixin(targets = "fuzs.diagonalblocks.common.impl.client.resources.model.RotatedVariant", remap = false)
public abstract class DiagonalPaneTurnedMixin implements PaneModels.Turned {
    @Shadow
    @Final
    private BlockStateModel.Unbaked variant;
    @Shadow
    @Final
    private Direction direction;

    @Override
    public BlockStateModel.Unbaked questsicons$unturned() {
        return variant;
    }

    @Override
    public Direction questsicons$stretched() {
        return direction;
    }
}
