package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.BigSlots;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Pack fix {@code cucumber_big_slots}, part 3 (only with Cucumber, the library of Mystical Agriculture): the clicks that Minecraft
 * answers with everything that is in a slot (number keys, the key for the other hand, an exchange with the item on the pointer).
 */
@Pseudo
@Mixin(targets = "com.blakebr0.cucumber.container.BaseContainerMenu", remap = false)
public abstract class CucumberBigSlotsMenuMixin extends AbstractContainerMenu {
    protected CucumberBigSlotsMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (!BigSlots.clicked(this, slot, button, input, player)) super.clicked(slot, button, input, player);
    }
}
