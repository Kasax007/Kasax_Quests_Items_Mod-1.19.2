package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.Cucumber;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack fix {@code cucumber_slot_saved} (only with Cucumber, the library of Mystical Agriculture): a change by shift-click is saved.
 * <p>
 * Minecraft adds to the stack that lies in a slot and then calls {@code setChanged()}. Cucumber's slots do nothing there, so the
 * block does not learn of it: what was shift-clicked onto a stack is gone after the chunk has been unloaded, if nothing else
 * in the block changes until then.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.slot.ResourceHandlerSlot", remap = false)
public abstract class CucumberSlotMixin {
    @Inject(method = "setChanged", at = @At("HEAD"), remap = false)
    private void questsicons$tellTheBlock(CallbackInfo ci) {
        Cucumber.slotChanged((Slot) (Object) this);
    }
}
