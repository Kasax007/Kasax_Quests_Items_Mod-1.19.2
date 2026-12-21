package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.kasax.questsicons.packfix.LedgerContainers;
import net.kasax.questsicons.packfix.PackFixLog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack fix {@code ledger_container_close} (only with Ledger, see PackFix): closing a container can no longer crash the
 * server through Ledger.
 * <p>
 * Ledger notes on the menu what a player puts into or takes out of a container and logs it when the screen closes
 * ({@code removed}). When an item changed after Ledger noted it, Ledger's own lookup fails with a NullPointerException
 * (see LedgerContainers). On a click or a closed screen the server only drops that packet, but the screen stays open, and
 * when the player then leaves, the same exception ends the server tick: the server crashed twice that way (Dreamcraft
 * community server, 20.12. 11:20 and 21.12.2026 13:09 UTC, the second time after Neruina had kicked the player).
 * <p>
 * Fix: before Ledger reads its note, a note whose keys no longer find themselves is rebuilt (Ledger then logs the change
 * as usual). Should Ledger's logging still throw, the exception is logged and the screen closes normally; other
 * exceptions are not touched.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class LedgerContainerCloseMixin {
    @Inject(method = "removed", at = @At("HEAD"))
    private void questsicons$rebuildLedgerNote(Player player, CallbackInfo ci) {
        LedgerContainers.beforeClose(this);
    }

    @WrapMethod(method = "removed")
    private void questsicons$closeDespiteLedger(Player player, Operation<Void> original) {
        try {
            original.call(player);
        } catch (RuntimeException e) {
            if (!LedgerContainers.thrownByLedger(e)) throw e;
            PackFixLog.ledgerCloseFailed(e);
        }
    }
}
