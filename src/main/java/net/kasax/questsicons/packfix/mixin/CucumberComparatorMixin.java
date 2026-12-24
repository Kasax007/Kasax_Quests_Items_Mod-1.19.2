package net.kasax.questsicons.packfix.mixin;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack fix {@code cucumber_big_slots}, part 1 (only with Cucumber, the library of Mystical Agriculture): a comparator shows how full
 * a machine really is, from 0 to 15.
 * <p>
 * Some slots hold more than one stack, but the signal is calculated as if one stack filled them. This number is what a slot has
 * room for (only the signal is calculated with it); never less than what lies in the slot, so no slot counts for more than full.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.CItemStacksHandler", remap = false)
public abstract class CucumberComparatorMixin {
    @Shadow(remap = false)
    protected abstract int getCapacity(int index, ItemVariant resource);

    @Inject(method = "getStackLimit(ILnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void questsicons$roomInTheSlot(int slot, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Math.max(getCapacity(slot, ItemVariant.of(stack)), stack.getCount()));
    }
}
