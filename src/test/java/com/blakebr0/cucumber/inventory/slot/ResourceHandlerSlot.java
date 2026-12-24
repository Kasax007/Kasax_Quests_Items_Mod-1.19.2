package com.blakebr0.cucumber.inventory.slot;

import com.blakebr0.cucumber.inventory.ItemStacksResourceHandler;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Stand-in for a slot of Cucumber. */
public class ResourceHandlerSlot extends Slot {
    private final ItemStacksResourceHandler handler;
    private final ItemStack stack;

    public ResourceHandlerSlot(ItemStacksResourceHandler handler, int index, ItemStack stack) {
        super(new SimpleContainer(0), index, 0, 0);
        this.handler = handler;
        this.stack = stack;
    }

    public ItemStacksResourceHandler getHandler() {
        return handler;
    }

    @Override
    public ItemStack getItem() {
        return stack;
    }
}
