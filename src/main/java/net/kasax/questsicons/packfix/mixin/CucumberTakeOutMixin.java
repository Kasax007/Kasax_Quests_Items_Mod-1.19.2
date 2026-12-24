package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.kasax.questsicons.packfix.Cucumber;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * Pack fix {@code cucumber_take_out} (only with Cucumber, the library of Mystical Agriculture): a click takes items out of the input
 * and fuel slots of a machine.
 * <p>
 * Cucumber allows a player to take them, but the slot then asks the rule for pipes, and pipes may only empty the output. So a click
 * and the drop key did nothing there; only shift-click and the number keys worked.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.slot.ResourceHandlerSlot", remap = false)
public abstract class CucumberTakeOutMixin {
    /** Minecraft only gets here when the player may take something. More than one stack at once would be too much for the pointer. */
    @WrapOperation(method = "remove(I)Lnet/minecraft/world/item/ItemStack;", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/blakebr0/cucumber/inventory/ItemStacksResourceHandler;extract(ILnet/fabricmc/fabric/api/transfer/v1/item/ItemVariant;"
                    + "ILnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)I"))
    private int questsicons$aPlayerIsNoPipe(@Coerce Object list, int slot, ItemVariant item, int amount, TransactionContext transaction,
                                            Operation<Integer> asAPipe) {
        int taken = asAPipe.call(list, slot, item, amount, transaction);
        return taken > 0 ? taken : Cucumber.extract(list, slot, item, Math.min(amount, item.toStack().getMaxStackSize()), transaction);
    }
}
