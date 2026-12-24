package net.kasax.questsicons.packfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.kasax.questsicons.packfix.ToolOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;

/** Pack fix {@code cucumber_tool_order}, part 2: lets the tool do its work when the block is gone, see {@link ToolOrder}. */
@Mixin(ServerPlayerGameMode.class)
public abstract class CucumberBlockBreakMixin {
    @WrapMethod(method = "destroyBlock")
    private boolean questsicons$toolAfterTheBlock(BlockPos pos, Operation<Boolean> original) {
        ToolOrder order = ToolOrder.begin(pos);
        try {
            boolean broken = original.call(pos);
            order.blockIsGone();
            return broken;
        } finally {
            order.end();
        }
    }
}
