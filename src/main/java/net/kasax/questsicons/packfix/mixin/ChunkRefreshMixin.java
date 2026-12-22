package net.kasax.questsicons.packfix.mixin;

import net.kasax.questsicons.packfix.BlockEntityClearing;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * Pack fix {@code chunk_refresh_kick} (see BlockEntityClearing): when a chunk lets go of its block entities, they are
 * told so over a copy of the list, because one of them (a jukebox) may make a mod look up its neighbours meanwhile.
 */
@Mixin(LevelChunk.class)
public abstract class ChunkRefreshMixin {
    @Redirect(method = "clearAllBlockEntities", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"))
    private void questsicons$overACopy(Collection<BlockEntity> blockEntities, Consumer<BlockEntity> setRemoved) {
        BlockEntityClearing.removeAll(blockEntities, BlockEntity::isRemoved, setRemoved);
    }
}
