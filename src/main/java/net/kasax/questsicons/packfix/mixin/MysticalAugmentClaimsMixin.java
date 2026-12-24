package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.kasax.questsicons.packfix.MysticalClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Pack fix {@code mystical_claims}, part 1 (only with Mystical Agriculture and Open Parties and Claims): the Tilling and Pathing augments
 * change many blocks with one click, and only the clicked one was checked. At the edge of somebody's claim they reached into it.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.augment.BlockTransforms", remap = false)
public abstract class MysticalAugmentClaimsMixin {
    @WrapMethod(method = "transformAt", remap = false)
    private static boolean questsicons$askToTill(UseOnContext context, BlockPos pos, ResourceKey<?> key, Operation<Boolean> original) {
        return MysticalClaims.mayTill(context, pos) && original.call(context, pos, key);
    }
}
