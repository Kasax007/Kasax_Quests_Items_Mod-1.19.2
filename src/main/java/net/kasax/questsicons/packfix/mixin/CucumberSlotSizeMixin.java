package net.kasax.questsicons.packfix.mixin;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.kasax.questsicons.packfix.BigSlots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Pack fix {@code cucumber_big_slots}, part 4 (only with Cucumber, the library of Mystical Agriculture): pipes, storage networks and
 * info displays see how much a slot really holds. From outside every slot had the size of one stack, even with 500 items in it.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.SidedInventoryWrapper", remap = false)
public abstract class CucumberSlotSizeMixin {
    @Shadow(remap = false)
    public abstract int getSlotLimit(int slot);

    /** Takes the place of the method in the parent class, which knows nothing about bigger slots. */
    protected int getCapacity(int index, ItemVariant resource) {
        int limit = getSlotLimit(index);
        return resource.isBlank() ? limit : BigSlots.capacity(limit, resource.toStack().getMaxStackSize());
    }
}
