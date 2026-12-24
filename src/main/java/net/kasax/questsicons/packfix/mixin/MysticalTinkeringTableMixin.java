package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.kasax.questsicons.packfix.MysticalTinkeringTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_duplicates}, part 1 (only with Mystical Agriculture): a Tinkering Table drops exactly what is in it.
 * <p>
 * While a tool lies in the table, the two augment slots show what is built into it, as real items, so that they can be taken out
 * (then the tool loses them). They belong to the tool and do not count on their own.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.tileentity.BaseInventoryTileEntity", remap = false)
public abstract class MysticalTinkeringTableMixin {
    @WrapOperation(method = "preRemoveSideEffects", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/Containers;dropContents(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/NonNullList;)V"))
    private void questsicons$augmentsStayInTheTool(Level level, BlockPos pos, NonNullList<ItemStack> items, Operation<Void> original) {
        original.call(level, pos, MysticalTinkeringTable.drops(this, items));
    }
}
