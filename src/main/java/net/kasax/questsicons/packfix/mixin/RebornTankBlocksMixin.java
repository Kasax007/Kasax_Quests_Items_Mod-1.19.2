package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.SavedTank;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pack fix {@code techreborn_tank_saved} (only with Tech Reborn), the blocks: every tank knows the block it belongs to.
 * <p>
 * Whatever wants to fill or empty a tank from outside asks its block for it, so it is told there. These are all blocks of Tech
 * Reborn that have a tank.
 */
@Pseudo
@Mixin(targets = {
        "techreborn.blockentity.storage.fluid.TankUnitBaseBlockEntity",
        "techreborn.blockentity.generator.BaseFluidGeneratorBlockEntity",
        "techreborn.blockentity.machine.misc.DrainBlockEntity",
        "techreborn.blockentity.machine.tier2.PumpBlockEntity",
        "techreborn.blockentity.machine.multiblock.FluidReplicatorBlockEntity",
        "techreborn.blockentity.machine.multiblock.IndustrialGrinderBlockEntity",
        "techreborn.blockentity.machine.multiblock.IndustrialSawmillBlockEntity"
}, remap = false)
public abstract class RebornTankBlocksMixin {
    @Inject(method = "getTank", at = @At("RETURN"), remap = false)
    private void questsicons$tellTheTank(CallbackInfoReturnable<Object> cir) {
        if (cir.getReturnValue() instanceof SavedTank tank) tank.questsicons$setBlock((BlockEntity) (Object) this);
    }
}
