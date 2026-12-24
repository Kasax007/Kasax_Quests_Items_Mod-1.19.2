package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;

/**
 * Pack fix {@code mystical_claims}: what Mystical Agriculture changes beyond the block that was clicked or beyond the machine's own
 * land. Claims go by chunks, so a block in the same chunk needs no question.
 */
public final class MysticalClaims {
    private static final String HARVESTER = "mystical_harvester";

    private MysticalClaims() {
    }

    /** Whether the player may till (or flatten) this block together with the one that was clicked. */
    public static boolean mayTill(UseOnContext context, BlockPos pos) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel() instanceof ServerLevel level) || sameChunk(pos, context.getClickedPos())) return true;
        return Claims.mayChange(level, player.getUUID(), player.getGameProfile().name(), pos);
    }

    /**
     * Whether a Harvester may take a crop. It does not know who placed it, so it acts for the one who claimed the land it stands on;
     * from land that nobody claimed it does not reach into a claim.
     */
    public static boolean mayHarvest(Level level, BlockPos harvester, BlockPos crop) {
        if (!(level instanceof ServerLevel serverLevel) || sameChunk(harvester, crop)) return true;
        UUID land = Land.owner(serverLevel, crop);
        if (land == null) return true;
        UUID owner = Land.owner(serverLevel, harvester);
        return land.equals(owner) || owner != null && Claims.mayChange(serverLevel, owner, HARVESTER, crop);
    }

    private static boolean sameChunk(BlockPos a, BlockPos b) {
        return a.getX() >> 4 == b.getX() >> 4 && a.getZ() >> 4 == b.getZ() >> 4;
    }

    /** Who claimed a chunk with Open Parties and Claims (looked up once; Quest Icons is not built against it). */
    private static final class Land {
        private static final MethodHandle API;
        private static final MethodHandle CLAIMS;
        private static final MethodHandle CLAIM;
        private static final MethodHandle OWNER;

        static {
            MethodHandle api = null;
            MethodHandle claims = null;
            MethodHandle claim = null;
            MethodHandle owner = null;
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> apiType = find("xaero.pac.common.server.api.OpenPACServerAPI");
                Class<?> claimsType = find("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI");
                Class<?> claimType = find("xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI");
                api = lookup.findStatic(apiType, "get", MethodType.methodType(apiType, MinecraftServer.class));
                claims = lookup.findVirtual(apiType, "getServerClaimsManager", MethodType.methodType(claimsType));
                claim = lookup.findVirtual(claimsType, "get", MethodType.methodType(claimType, Identifier.class, int.class, int.class));
                owner = lookup.findVirtual(claimType, "getPlayerId", MethodType.methodType(UUID.class));
            } catch (ReflectiveOperationException e) {
                PackFixes.LOGGER.warn("Pack fix mystical_claims does not fit this version of Open Parties and Claims, the Harvester "
                        + "does not ask it: {}", e.toString());
                api = null;
            }
            API = api;
            CLAIMS = claims;
            CLAIM = claim;
            OWNER = owner;
        }

        private static Class<?> find(String name) throws ClassNotFoundException {
            return Class.forName(name, false, MysticalClaims.class.getClassLoader());
        }

        /** Null if nobody claimed the chunk. */
        static UUID owner(ServerLevel level, BlockPos pos) {
            if (API == null) return null;
            try {
                Object claim = CLAIM.invoke(CLAIMS.invoke(API.invoke(level.getServer())), level.dimension().identifier(),
                        pos.getX() >> 4, pos.getZ() >> 4);
                return claim == null ? null : (UUID) OWNER.invoke(claim);
            } catch (Throwable e) {
                if (e instanceof Error error) throw error;
                throw e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
            }
        }
    }
}
