package net.kasax.questsicons.packfix.mixin;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Pack fix {@code mystical_duplicates}, part 4 (only with Mystical Agriculture): the Enchanter's result always belongs to what lies in
 * it.
 */
@Pseudo
@Mixin(targets = "com.blakebr0.mysticalagriculture.container.EnchanterContainer", remap = false)
public abstract class MysticalEnchanterMenuMixin extends AbstractContainerMenu {
    protected MysticalEnchanterMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (!player.level().isClientSide()) slotsChanged(new SimpleContainer(0));
        super.clicked(slot, button, input, player);
    }
}
