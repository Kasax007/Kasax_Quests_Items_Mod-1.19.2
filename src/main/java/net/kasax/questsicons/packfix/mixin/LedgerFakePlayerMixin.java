package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.kasax.questsicons.packfix.LedgerPlayers;
import net.minecraft.server.players.NameAndId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Pack fix {@code ledger_fake_players} (only with Ledger, see PackFix): an action of a player that never joined the server
 * no longer stops Ledger from saving anything.
 * <p>
 * Ledger writes a player into its {@code players} table, with the name, when the player joins. When it saves a batch of
 * actions, it looks up the player of each action there and adds a missing one with the UUID only
 * ({@code getOrCreatePlayerId}). {@code player_name} must not be empty, so the database refuses that row, the whole batch
 * (up to 1000 actions) fails, and Ledger tries the same batch again and again: from then on nothing is saved, the queue only
 * grows in memory, and {@code /ledger inspect} finds nothing new. The fake players that machines of other mods use to break
 * or place blocks never join, so one such action is enough (Dreamcraft community server, 19.12.2026: 185,000 actions stuck
 * after 11 hours).
 * <p>
 * Fix: while Ledger saves the batch, the profile of the acting player is noted; when Ledger does not know that player, its
 * row is added first with the profile's name, by Ledger's own {@code insertOrUpdatePlayer} (as on a join). The action is
 * then saved under that name. Players Ledger already knows are not touched.
 */
@Pseudo
@Mixin(targets = "com.github.quiltservertools.ledger.database.DatabaseManager", remap = false)
public abstract class LedgerFakePlayerMixin {
    @Shadow(remap = false)
    private Integer getPlayerId(UUID playerId) {
        throw new AssertionError();
    }

    /** In the batch insert: the profile whose player id Ledger looks up next. */
    @ModifyExpressionValue(method = "insertActions$lambda$2", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/github/quiltservertools/ledger/actions/ActionType;getSourceProfile()Lnet/minecraft/server/players/NameAndId;"))
    private static NameAndId questsicons$noteProfile(NameAndId profile) {
        LedgerPlayers.note(profile);
        return profile;
    }

    @Inject(method = "getOrCreatePlayerId", at = @At("HEAD"), remap = false)
    private void questsicons$addNamedPlayer(UUID playerId, CallbackInfoReturnable<Integer> cir) {
        NameAndId profile = LedgerPlayers.take(playerId);
        if (profile != null && getPlayerId(playerId) == null) {
            LedgerPlayers.add(this, playerId, profile.name());
        }
    }
}
