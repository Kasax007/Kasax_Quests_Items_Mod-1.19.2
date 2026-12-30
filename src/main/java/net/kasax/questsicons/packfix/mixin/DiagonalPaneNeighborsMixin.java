package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.kasax.questsicons.packfix.PaneModels;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

/**
 * Pack fix {@code diagonal_panes} (only with Diagonal Windows, on the client), the normal panes: one that stands beside a diagonal pane
 * connects to it. This is done when all models are finished, after what other mods add to them.
 */
@Mixin(ModelManager.class)
public abstract class DiagonalPaneNeighborsMixin {
    @ModifyReturnValue(method = "createBlockStateToModelDispatch", at = @At("RETURN"))
    private static Map<BlockState, BlockStateModel> questsicons$connect(Map<BlockState, BlockStateModel> models) {
        return PaneModels.besideDiagonal(models);
    }
}
