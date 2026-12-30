package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.kasax.questsicons.packfix.PaneModels;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher.MultiPartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code diagonal_panes} (only with Diagonal Windows, on the client), the diagonal panes: each part of the model knows how it
 * stands and what is around it.
 */
@Pseudo
@Mixin(targets = "fuzs.diagonalblocks.common.impl.client.resources.translator.WindowMultiPartTranslator", remap = false)
public abstract class DiagonalPanePartsMixin {
    @ModifyReturnValue(method = "applyAdditionalSelectors", at = @At("RETURN"), remap = false)
    private MultiPartDefinition questsicons$lookAround(MultiPartDefinition pane) {
        return PaneModels.diagonal(pane);
    }
}
