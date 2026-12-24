package net.kasax.questsicons.packfix;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Pack fix {@code cucumber_big_slots}: some slots of Mystical Agriculture hold up to 512 items. Minecraft's own screens never have
 * more than one stack in a slot, so some clicks hand out all of it at once, and Minecraft cannot save a stack that big.
 */
public final class BigSlots {
    private BigSlots() {
    }

    /**
     * How many items a slot of Cucumber has room for, as the machine itself counts it: a big slot takes fewer of the items that make
     * small stacks.
     */
    public static int capacity(int slotLimit, int maxStackSize) {
        if (slotLimit <= Item.DEFAULT_MAX_STACK_SIZE) return Math.min(slotLimit, maxStackSize);
        return maxStackSize < Item.DEFAULT_MAX_STACK_SIZE ? slotLimit * maxStackSize / Item.DEFAULT_MAX_STACK_SIZE : slotLimit;
    }

    /** Does this slot hold more than one stack? */
    public static boolean isBig(ItemStack inTheSlot) {
        return inTheSlot.getCount() > inTheSlot.getMaxStackSize();
    }

    /** True when this click has been answered here: it would have moved more than one stack at once. */
    public static boolean clicked(AbstractContainerMenu menu, int index, int button, ContainerInput input, Player player) {
        if (index < 0 || index >= menu.slots.size()) return false;
        Slot slot = menu.slots.get(index);
        ItemStack inTheSlot = slot.getItem();
        if (!isBig(inTheSlot)) return false;
        if (input == ContainerInput.SWAP) {
            // an empty place gets one stack; nothing is exchanged for a pile
            Inventory inventory = player.getInventory();
            boolean aPlace = button >= 0 && button < Inventory.getSelectionSize() || button == Inventory.SLOT_OFFHAND;
            if (aPlace && inventory.getItem(button).isEmpty() && slot.mayPickup(player)) {
                inventory.setItem(button, slot.safeTake(inTheSlot.getMaxStackSize(), Integer.MAX_VALUE, player));
            }
            return true;
        }
        if (input != ContainerInput.PICKUP) return false;
        ItemStack onThePointer = menu.getCarried();
        return !onThePointer.isEmpty() && !ItemStack.isSameItemSameComponents(onThePointer, inTheSlot) && slot.mayPlace(onThePointer);
    }
}
