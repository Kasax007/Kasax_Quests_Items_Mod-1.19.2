package net.kasax.questsicons.packfix.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pack fix {@code cucumber_big_slots}, part 2 (only with Cucumber, the library of Mystical Agriculture): one click takes one stack at
 * most out of a slot that holds more. Minecraft cannot save a bigger one in a player's inventory or on the ground.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.slot.ResourceHandlerSlot", remap = false)
public abstract class CucumberOneStackMixin {
    @ModifyVariable(method = "remove(I)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), argsOnly = true, remap = false)
    private int questsicons$oneStackAtMost(int amount) {
        return Math.min(amount, ((Slot) (Object) this).getItem().getMaxStackSize());
    }
}
