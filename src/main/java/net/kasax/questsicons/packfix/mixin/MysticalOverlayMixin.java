package net.kasax.questsicons.packfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Pack fix {@code mystical_overlay} (only with Mystical Agriculture, on the client): who looks at an Awakening Altar can read how
 * much essence is still missing.
 * <p>
 * The colour of these texts has no opacity. Minecraft 26.3 takes that literally and draws nothing.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.client.handler.GuiOverlayHandler", remap = false)
public abstract class MysticalOverlayMixin {
    @ModifyConstant(method = "drawEssenceRequirements", constant = @Constant(intValue = 0xF9FFFE), remap = false)
    private static int questsicons$opaque(int colour) {
        return 0xFF000000 | colour;
    }
}
