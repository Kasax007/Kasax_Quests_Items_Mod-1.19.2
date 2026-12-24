package com.blakebr0.cucumber.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/** Stand-in for the item list of Cucumber, which is not there in the tests: only what the pack fixes look up. */
public class ItemStacksResourceHandler {
    protected final NonNullList<ItemStack> stacks;

    public ItemStacksResourceHandler(int size) {
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    protected void onContentsChanged(int index, ItemStack previousContents) {
    }
}
