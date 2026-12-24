package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.kasax.questsicons.packfix.Cucumber;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * Pack fix {@code mystical_altars} (only with Mystical Agriculture): the Infusion Altar and the Awakening Altar only see what lies
 * on the pedestals now.
 * <p>
 * Both copy the items of the pedestals into a list before they look for a recipe, but never take out what is no longer there. The
 * list is emptied first now, so a recipe only fits what is really there.
 */
@Pseudo
@Mixin(targets = {"com.blakebr0.mysticalagriculture.tileentity.InfusionAltarTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.AwakeningAltarTileEntity"}, remap = false)
public abstract class MysticalAltarsMixin {
    /** The first item of the list is the one on the altar itself: before it goes in, the list is emptied. */
    @WrapOperation(method = "updateRecipeInventory", remap = false, at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Lcom/blakebr0/cucumber/inventory/CItemStacksHandler;set(ILnet/fabricmc/fabric/api/transfer/v1/item/ItemVariant;I)V"))
    private void questsicons$forgetOldPedestals(@Coerce Object list, int slot, ItemVariant item, int amount, Operation<Void> original) {
        Cucumber.clear(list);
        original.call(list, slot, item, amount);
    }
}
