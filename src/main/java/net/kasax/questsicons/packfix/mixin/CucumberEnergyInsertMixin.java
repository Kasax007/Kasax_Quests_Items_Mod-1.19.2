package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pack fix {@code cucumber_energy_insert} (only with Cucumber, the library of Mystical Agriculture): a machine without room for
 * more energy takes nothing.
 * <p>
 * It could answer with a negative amount. Tech Reborn's cables and every other source that uses the Energy API treat that as an
 * error in every tick.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.energy.CEnergyStorage", remap = false)
public abstract class CucumberEnergyInsertMixin {
    @ModifyReturnValue(method = "insert", at = @At("RETURN"), remap = false)
    private long questsicons$neverLessThanNothing(long inserted) {
        return Math.max(0, inserted);
    }
}
