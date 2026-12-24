package com.jaquadro.minecraft.storagedrawers.api.storage;

/** Stand-in for the drawer of Storage Drawers, which is not there in the tests: only what the pack fix looks up. */
public interface IDrawer {
    int getStoredItemCount();

    int getRemainingCapacity();

    /** Returns what could not be moved. */
    int adjustStoredItemCount(int amount);
}
