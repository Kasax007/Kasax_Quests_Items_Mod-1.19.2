package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.kasax.questsicons.packfix.DrawerBalance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Pack fix {@code drawer_balance_loop} (only with Storage Drawers, see PackFix): the balancing of the Balanced Fill Upgrade
 * always comes to an end, and to the right one.
 * <p>
 * Storage Drawers 26.3.0.1 spreads an item over all drawers of a network that hold it and carry the upgrade
 * ({@code StorageUtil.rebalanceDrawers}). Its arithmetic is made for drawers of the same size, and those stay with it. All others
 * are balanced by {@link DrawerBalance}.
 */
@Pseudo
@Mixin(targets = "com.jaquadro.minecraft.storagedrawers.storage.StorageUtil", remap = false)
public abstract class DrawerBalanceMixin {
    /** The list of the drawers to balance. Storage Drawers goes on with the ones that come back, and has nothing to do with none. */
    @ModifyExpressionValue(method = "rebalanceDrawers(Ljava/util/stream/Stream;)V", remap = false,
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;", ordinal = 0, remap = false))
    private static List<?> questsicons$balanceDifferentSizes(List<?> drawers) {
        return DrawerBalance.balance(drawers);
    }
}
