package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.kasax.questsicons.packfix.TickClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/**
 * Pack fix {@code mcjtylib_item_views} (only with McJtyLib, the library of RFTools): the list of an inventory's slots is made once
 * for an action.
 * <p>
 * McJtyLib makes one adapter for an action and asks it several times for the slots of the inventory. The slots in the list are live,
 * only the list itself is kept, and only by this one adapter, until the tick is over.
 */
@Pseudo
@Mixin(targets = "mcjty.lib.varia.ItemStorageAdapter", remap = false)
public abstract class McjtyItemViewsMixin {
    @Unique
    private List<StorageView<ItemVariant>> questsicons$views;
    @Unique
    private int questsicons$tick;

    @WrapMethod(method = "views", remap = false)
    private List<StorageView<ItemVariant>> questsicons$once(Operation<List<StorageView<ItemVariant>>> make) {
        int now = TickClock.now();
        if (questsicons$views == null || questsicons$tick != now) {
            questsicons$views = make.call();
            questsicons$tick = now;
        }
        return questsicons$views;
    }
}
