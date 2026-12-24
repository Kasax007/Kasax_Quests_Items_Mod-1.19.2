package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.kasax.questsicons.packfix.ToolOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Pack fix {@code cucumber_tool_order}, part 1 (only with Cucumber, the library of Mystical Agriculture): the tools of other mods work
 * when the block is gone.
 * <p>
 * Minecraft removes a block and then lets the tool do its work. Cucumber turns that around for every tool in the game, because the
 * tools of Mystical Agriculture want to see the block. Tech Reborn's drill and jackhammers put a block of dirt in the place of
 * the mined one to find out which side the player looks at, and take it away again: the block they were used on gave nothing.
 */
@Mixin(ItemStack.class)
public abstract class CucumberToolOrderMixin {
    @Shadow
    public abstract Item getItem();

    @WrapMethod(method = "mineBlock")
    private void questsicons$whenTheBlockIsGone(Level level, BlockState state, BlockPos pos, Player player, Operation<Void> original) {
        if (level.isClientSide() || level.getBlockState(pos).isAir()
                || !ToolOrder.later(getItem().getClass(), pos, () -> original.call(level, state, pos, player))) {
            original.call(level, state, pos, player);
        }
    }
}
