package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.Cucumber;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Pack fix {@code mystical_enchanter} (only with Mystical Agriculture): the Enchanter asks whether two enchantments go together, and
 * refused exactly when they do. A sword with Unbreaking could not get Sharpness, one with Smite could. And every ingredient
 * costs what its recipe says.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.crafting.recipe.EnchanterRecipe", remap = false)
public abstract class MysticalEnchanterMixin {
    @Shadow(remap = false)
    @Final
    private List<?> inputs;

    /** The answer to "is this enchantment in the way of the new one?". */
    @ModifyExpressionValue(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;I)Lnet/minecraft/world/item/ItemStack;", remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
    private boolean questsicons$inTheWay(boolean compatible) {
        return !compatible;
    }

    /** Which ingredient of the recipe says how many items of this stack are used up? */
    @ModifyExpressionValue(method = "getRemainingItems(Lnet/minecraft/world/item/crafting/CraftingInput;I)Lnet/minecraft/core/NonNullList;",
            remap = false, at = @At(value = "INVOKE", remap = false, target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
    private Object questsicons$itsOwnPrice(Object bySlot, @Local(ordinal = 0) ItemStack stack) {
        for (Object ingredient : inputs) if (Cucumber.fits(ingredient, stack)) return ingredient;
        return bySlot;
    }
}
