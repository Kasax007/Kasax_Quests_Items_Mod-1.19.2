package net.kasax.questsicons.packfix.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Comparator;

/**
 * Pack fix {@code mystical_soul_jars} (only with Mystical Agriculture): souls are collected with any number of jars in the inventory.
 * <p>
 * The jars that already hold such souls come first. The comparison for this contradicts itself (of two such jars each one comes
 * before the other), and Java notices that from 32 jars on and gives up. A jar compared with itself tells what it is.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.handler.MobSoulHandler", remap = false)
public abstract class MysticalSoulJarsMixin {
    @ModifyArg(method = "getValidSoulJars", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;sorted(Ljava/util/Comparator;)Ljava/util/stream/Stream;"), remap = false)
    private static Comparator<ItemStack> questsicons$jarsWithSoulsFirst(Comparator<ItemStack> contradicting) {
        return Comparator.comparingInt(jar -> contradicting.compare(jar, jar) < 0 ? 0 : 1);
    }
}
