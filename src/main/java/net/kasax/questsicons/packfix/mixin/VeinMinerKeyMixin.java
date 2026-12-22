package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.VeinMinerKey;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code vein_miner_key} (only with Profet's Veinminer, see PackFix): the mod asks in one place whether the
 * player sneaks before a broken ore starts a vein. A held vein miner key (client.VeinMinerKeyClient) counts as well.
 */
@Pseudo
@Mixin(targets = "io.github.profetgit.veinminer.server.Hooks", remap = false)
public abstract class VeinMinerKeyMixin {
    @ModifyExpressionValue(
            method = "blockBroken(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isShiftKeyDown()Z"))
    private static boolean questsicons$sneakOrKey(boolean sneaking, @Local(argsOnly = true) ServerPlayer player) {
        return VeinMinerKey.starts(sneaking, player.getUUID());
    }
}
