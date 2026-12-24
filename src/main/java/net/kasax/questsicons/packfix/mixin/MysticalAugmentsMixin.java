package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.kasax.questsicons.packfix.AugmentBonus;
import net.kasax.questsicons.packfix.EtherealWings;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Pack fix {@code mystical_augments} (only with Mystical Agriculture): the bonus of an armour augment ends when the armour comes off.
 * <p>
 * A note about an earlier object of the player counts as none. The augment then gives its bonus to the player as they are now, and
 * the new note takes it away from the right one. The flight augment does not end the flight of the Ethereal Wings (part 3).
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.api.lib.AbilityCache", remap = false)
public abstract class MysticalAugmentsMixin {
    @Shadow(remap = false)
    @Final
    private Map<String, Map<String, Runnable>> cache;

    @Shadow(remap = false)
    private static String getPlayerKey(Player player) {
        throw new AssertionError();
    }

    @ModifyVariable(method = "add(Ljava/lang/String;Lnet/minecraft/world/entity/player/Player;Ljava/lang/Runnable;)V",
            at = @At("HEAD"), argsOnly = true, remap = false)
    private Runnable questsicons$notePlayer(Runnable takeAway, @Local(argsOnly = true) String augment, @Local(argsOnly = true) Player player) {
        boolean flight = augment.equals("mysticalagriculture:flight");
        return new AugmentBonus(player, flight ? () -> EtherealWings.outlast(takeAway, player) : takeAway);
    }

    @Inject(method = "isCached(Ljava/lang/String;Lnet/minecraft/world/entity/player/Player;)Z", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void questsicons$onlyThisPlayer(String augment, Player player, CallbackInfoReturnable<Boolean> cir) {
        Map<String, Runnable> notes = cache.get(augment);
        if (notes != null && AugmentBonus.isOutdated(notes.get(getPlayerKey(player)), player)) cir.setReturnValue(false);
    }
}
