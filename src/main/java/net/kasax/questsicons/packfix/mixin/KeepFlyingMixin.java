package net.kasax.questsicons.packfix.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack fix {@code flight_cut_off}: PlayerAbilityLib (part of Essential Commands) looks at a player's abilities whenever
 * they are sent, and finds out whether another mod has allowed flying. It lets the other mod have its way, but its way
 * of finding out ends the flight: it forbids flying for a moment. An RFTools flight field sends the abilities anew every
 * nine seconds, and everybody who flies there drops each time. Now a flight goes on when flying is still allowed after
 * the look. (Priority above PlayerAbilityLib's own mixin: the second part has to come after its look.)
 */
@Mixin(value = ServerPlayer.class, priority = 1500)
public abstract class KeepFlyingMixin extends Player {
    @Unique
    private boolean questsicons$wasFlying;

    private KeepFlyingMixin(Level level, GameProfile profile) {
        super(level, profile);
    }

    @Inject(method = "onUpdateAbilities", at = @At("HEAD"))
    private void questsicons$beforeTheLook(CallbackInfo ci) {
        questsicons$wasFlying = getAbilities().flying;
    }

    @Inject(method = "onUpdateAbilities", at = @At(value = "NEW",
            target = "(Lnet/minecraft/world/entity/player/Abilities;)Lnet/minecraft/network/protocol/game/ClientboundPlayerAbilitiesPacket;"))
    private void questsicons$afterTheLook(CallbackInfo ci) {
        Abilities abilities = getAbilities();
        if (questsicons$wasFlying && abilities.mayfly) abilities.flying = true;
    }
}
