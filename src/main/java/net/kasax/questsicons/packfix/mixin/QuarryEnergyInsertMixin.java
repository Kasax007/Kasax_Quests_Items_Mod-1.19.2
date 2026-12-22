package net.kasax.questsicons.packfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pack fix {@code quarryplus_energy_overflow}: a quarry of QuarryPlus multiplies the offered energy into its own unit
 * before it looks how much fits. Tech Reborn's cables ask "how much would you take?" with the largest number there is;
 * the product overflows and the quarry answers "-1". Behind a Tesseract that is an error in every cable in every tick,
 * and Neruina stops the server after ten of them. Now the offer is cut to what fits first (one more than the free
 * space, so that the last bit is still filled up as before).
 */
@Pseudo
@Mixin(targets = "com.yogpc.qp.fabric.integration.RebornEnergyStorage", remap = false)
public abstract class QuarryEnergyInsertMixin {
    @Shadow(remap = false)
    public abstract long getAmount();

    @Shadow(remap = false)
    public abstract long getCapacity();

    @ModifyVariable(method = "insert", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private long questsicons$onlyWhatFits(long offered) {
        return Math.min(offered, Math.max(0, getCapacity() - getAmount()) + 1);
    }
}
