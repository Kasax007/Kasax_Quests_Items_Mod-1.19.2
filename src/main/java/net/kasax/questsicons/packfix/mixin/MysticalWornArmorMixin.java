package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code mystical_augments}, part 2 (only with Mystical Agriculture): the augments of armour work while the armour is worn. The
 * hands do not count.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.api.util.AugmentUtils", remap = false)
public abstract class MysticalWornArmorMixin {
    @WrapOperation(method = "getArmorAugments", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/entity/player/Player;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack questsicons$onlyWhatIsWorn(Player player, EquipmentSlot slot, Operation<ItemStack> original) {
        return slot.isArmor() ? original.call(player, slot) : ItemStack.EMPTY;
    }
}
