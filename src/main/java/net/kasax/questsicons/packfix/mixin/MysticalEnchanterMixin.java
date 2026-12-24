package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_enchanter} (only with Mystical Agriculture): the Enchanter asks whether two enchantments go together, and
 * refused exactly when they do. A sword with Unbreaking could not get Sharpness, one with Smite could.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.crafting.recipe.EnchanterRecipe", remap = false)
public abstract class MysticalEnchanterMixin {
    /** The answer to "is this enchantment in the way of the new one?". */
    @ModifyExpressionValue(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;I)Lnet/minecraft/world/item/ItemStack;", remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
    private boolean questsicons$inTheWay(boolean compatible) {
        return !compatible;
    }
}
