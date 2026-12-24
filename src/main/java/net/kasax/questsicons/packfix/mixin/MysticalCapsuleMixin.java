package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.ClumpedOrbs;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack fix {@code mystical_duplicates}, part 5 (only with Mystical Agriculture): Experience Capsules and Clumps count the same points.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.handler.ExperienceCapsuleHandler", remap = false)
public abstract class MysticalCapsuleMixin {
    @Inject(method = "onPlayerPickupXp", at = @At("RETURN"), remap = false)
    private static void questsicons$restIsForThePlayer(Player player, ExperienceOrb orb, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) ClumpedOrbs.settle(orb);
    }
}
