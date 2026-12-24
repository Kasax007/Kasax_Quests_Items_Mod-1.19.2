package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.kasax.questsicons.packfix.Cucumber;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * Pack fix {@code mystical_fuel} (only with Mystical Agriculture): a machine that burns a bucket of lava keeps the empty bucket in its
 * fuel slot, as a furnace does. (Hoppers may take it out there: the machines allow that already.)
 */
@Pseudo
@Mixin(targets = {"com.blakebr0.mysticalagriculture.tileentity.EssenceFurnaceTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.HarvesterTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.OreInfuserTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.ReprocessorTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.SoulExtractorTileEntity",
        "com.blakebr0.mysticalagriculture.tileentity.SouliumSpawnerTileEntity"}, remap = false)
public abstract class MysticalFuelMixin {
    /** The first thing a machine takes out of its slots in a tick is the fuel. */
    @WrapOperation(method = "tick", remap = false, at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Lcom/blakebr0/cucumber/inventory/CItemStacksHandler;extract(ILnet/fabricmc/fabric/api/transfer/v1/item/ItemVariant;"
                    + "ILnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;Z)I"))
    private static int questsicons$keepTheBucket(@Coerce Object list, int slot, ItemVariant fuel, int amount, TransactionContext transaction,
                                                 boolean always, Operation<Integer> original) {
        int burnt = original.call(list, slot, fuel, amount, transaction, always);
        ItemStackTemplate left = fuel.getItem().getCraftingRemainder();
        if (burnt > 0 && left != null) Cucumber.insert(list, slot, ItemVariant.of(left.create()), left.count(), transaction);
        return burnt;
    }
}
