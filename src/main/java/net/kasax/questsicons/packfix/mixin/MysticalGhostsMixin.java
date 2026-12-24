package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.kasax.questsicons.packfix.Shaders;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_overlay} (only with Mystical Agriculture, on the client): the ghost pedestals around an altar, which show
 * where the real ones belong, are there with a shader pack as well.
 * <p>
 * Cucumber draws them with a pipeline of its own, and Iris leaves out what it does not know. With a shader pack they are therefore
 * drawn like a moving block of the game. That is not see-through, so they are half as big: nobody takes them for real ones.
 */
@Pseudo
@Mixin(targets = {"com.blakebr0.mysticalagriculture.client.tesr.renderer.InfusionAltarRenderer",
        "com.blakebr0.mysticalagriculture.client.tesr.renderer.AwakeningAltarRenderer"}, remap = false)
public abstract class MysticalGhostsMixin {
    private static final String INFUSION = "submit(Lcom/blakebr0/mysticalagriculture/client/tesr/state/InfusionAltarRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
    private static final String AWAKENING = "submit(Lcom/blakebr0/mysticalagriculture/client/tesr/state/AwakeningAltarRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @ModifyExpressionValue(method = {INFUSION, AWAKENING}, remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/blakebr0/cucumber/client/ModRenderTypes;ghostBlock()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType questsicons$knownToIris(RenderType ghost) {
        return Shaders.inUse() ? RenderTypes.translucentMovingBlock() : ghost;
    }

    @WrapOperation(method = {INFUSION, AWAKENING}, remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/client/renderer/block/BlockModelRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void questsicons$halfAsBig(BlockModelRenderState pedestal, PoseStack matrix, SubmitNodeCollector collector, int light, int overlay,
                                       int outline, Operation<Void> submit) {
        if (Shaders.inUse()) {
            matrix.translate(0.25F, 0, 0.25F);
            matrix.scale(0.5F, 0.5F, 0.5F);
        }
        submit.call(pedestal, matrix, collector, light, overlay, outline);
    }
}
