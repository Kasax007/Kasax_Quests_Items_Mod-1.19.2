package net.kasax.questsicons.packfix.mixin;

import com.mojang.serialization.Codec;
import net.kasax.questsicons.packfix.Cucumber;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Pack fix {@code cucumber_unknown_items} (only with Cucumber, the library of Mystical Agriculture): an item that no longer exists
 * (its mod was removed) is gone, but nothing else in the same machine.
 * <p>
 * The items of a machine are read as a list. One that cannot be read was left out, the list was then too short for the machine,
 * and the machine lost everything it held. The place stays empty now, as in Minecraft's own chests. An item of which only a part
 * cannot be read stays without this part.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.inventory.CItemStacksHandler", remap = false)
public abstract class CucumberUnknownItemsMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/Codec;listOf()Lcom/mojang/serialization/Codec;"), remap = false)
    private Codec<List<ItemStack>> questsicons$onlyThisPlaceIsEmpty(Codec<ItemStack> item) {
        return Cucumber.everyPlace(item);
    }
}
