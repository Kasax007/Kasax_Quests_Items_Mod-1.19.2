package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_duplicates}, part 2 (only with Mystical Agriculture): the Harvester stores exactly what it harvested.
 * <p>
 * When a part of a stack fits onto one that is there already, only the rest goes into the next free slot.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.tileentity.HarvesterTileEntity", remap = false)
public abstract class MysticalHarvesterMixin {
    @ModifyExpressionValue(method = "addItemToInventory", remap = false, at = @At(value = "INVOKE", ordinal = 1, remap = false,
            target = "Lnet/minecraft/world/item/ItemStack;getCount()I"))
    private int questsicons$onlyTheRest(int whole, @Local(ordinal = 0) int rest) {
        return Math.min(whole, rest);
    }
}
