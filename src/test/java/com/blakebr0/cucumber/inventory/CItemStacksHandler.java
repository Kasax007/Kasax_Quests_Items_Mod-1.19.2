package com.blakebr0.cucumber.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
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

    /** Pipes may not take anything out of this one. */
    public int extract(int index, ItemVariant resource, int amount, TransactionContext transaction, boolean bypass) {
        if (!bypass) return 0;
        int taken = Math.min(amount, stacks.get(index).getCount());
        stacks.get(index).shrink(taken);
        return taken;
    }

    @Override
    protected void onContentsChanged(int slot, ItemStack oldStack) {
        told.add(slot + ": " + oldStack.getCount());
    }
}
