package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Pack fix {@code mystical_claims}: what Mystical Agriculture changes beyond the block that was clicked or beyond the machine's own
 * land. Claims go by chunks, so a block in the same chunk needs no question.
 */
public final class MysticalClaims {
    /** An id that belongs to nobody: with it a machine may only do what a claim allows everybody. */
    private static final UUID NOBODY = UUID.nameUUIDFromBytes("mystical_harvester".getBytes(StandardCharsets.UTF_8));

    private MysticalClaims() {
    }

    /** Whether the player may till (or flatten) this block together with the one that was clicked. */
    public static boolean mayTill(UseOnContext context, BlockPos pos) {
        if (!(context.getPlayer() instanceof ServerPlayer player) || !(context.getLevel() instanceof ServerLevel level)
                || sameChunk(pos, context.getClickedPos())) return true;
        return level.mayInteract(player, pos) && OpenClaims.mayChange(level, player, pos);
    }

    /**
     * Whether a Harvester may take a crop. It does not know who placed it, so it acts for the one who claimed the land it stands on;
     * from land that nobody claimed it only takes what everybody may take.
     */
    public static boolean mayHarvest(Level level, BlockPos harvester, BlockPos crop) {
        if (!(level instanceof ServerLevel serverLevel) || sameChunk(harvester, crop)) return true;
        UUID land = OpenClaims.owner(serverLevel, crop);
        if (land == null) return true;
        UUID owner = OpenClaims.owner(serverLevel, harvester);
        return land.equals(owner) || OpenClaims.hasAccess(serverLevel, owner == null ? NOBODY : owner, crop);
    }

    private static boolean sameChunk(BlockPos a, BlockPos b) {
        return a.getX() >> 4 == b.getX() >> 4 && a.getZ() >> 4 == b.getZ() >> 4;
    }
}
