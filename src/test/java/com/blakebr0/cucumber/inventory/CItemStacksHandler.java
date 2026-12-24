package com.blakebr0.cucumber.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Stand-in for the item list of a block of Cucumber: it notes what it is told. */
public class CItemStacksHandler extends ItemStacksResourceHandler {
    public final List<String> told = new ArrayList<>();

    public CItemStacksHandler(int size) {
        super(size);
    }

    public NonNullList<ItemStack> getStacks() {
        return stacks;
    }

    @Override
    protected void onContentsChanged(int slot, ItemStack oldStack) {
        told.add(slot + ": " + oldStack.getCount());
    }
}
