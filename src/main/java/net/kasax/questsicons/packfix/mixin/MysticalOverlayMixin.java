package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.Cucumber;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import java.util.Map;

/**
 * Pack fix {@code mystical_overlay} (only with Mystical Agriculture, on the client): who looks at an Awakening Altar can read how
 * much essence is still missing.
 * <p>
 * The colour of these texts has no opacity. Minecraft 26.3 takes that literally and draws nothing. And the text goes by the size of
 * the stack it is drawn for, which is always one, not the ten of the recipe: "-2/1" instead of "7/10".
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.client.handler.GuiOverlayHandler", remap = false)
public abstract class MysticalOverlayMixin {
    @ModifyConstant(method = "drawEssenceRequirements", constant = @Constant(intValue = 0xF9FFFE), remap = false)
    private static int questsicons$opaque(int colour) {
        return 0xFF000000 | colour;
    }

    @WrapOperation(method = "drawEssenceRequirements", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/blakebr0/mysticalagriculture/client/handler/GuiOverlayHandler;getEssenceDisplayName(Lnet/minecraft/world/item/ItemStack;I)Ljava/lang/String;"))
    private static String questsicons$outOfHowMany(ItemStack one, int missing, Operation<String> text, @Local Map.Entry<?, ?> essence) {
        return text.call(one.copyWithCount(Cucumber.count(essence.getKey(), one.getCount())), missing);
    }
}
