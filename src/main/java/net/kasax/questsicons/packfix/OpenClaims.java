package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;

/**
 * Asks Open Parties and Claims itself, through its public interface (looked up once; Quest Icons is not built against it). The question
 * of {@link Claims} is heard by every mod that listens for broken blocks, and some of them already act on it.
 */
final class OpenClaims {
    private static final MethodHandle API;
    private static final MethodHandle CLAIMS;
    private static final MethodHandle CLAIM;
    private static final MethodHandle OWNER;
    private static final MethodHandle PROTECTION;
    private static final MethodHandle PROTECTED;
    private static final MethodHandle ACCESS;

    static {
        MethodHandle api = null;
        MethodHandle claims = null;
        MethodHandle claim = null;
        MethodHandle owner = null;
        MethodHandle protection = null;
        MethodHandle isProtected = null;
        MethodHandle access = null;
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> apiType = find("server.api.OpenPACServerAPI");
            Class<?> claimsType = find("server.claims.api.IServerClaimsManagerAPI");
            Class<?> claimType = find("claims.player.api.IPlayerChunkClaimAPI");
            Class<?> protectionType = find("server.claims.protection.api.IChunkProtectionAPI");
            claims = lookup.findVirtual(apiType, "getServerClaimsManager", MethodType.methodType(claimsType));
            claim = lookup.findVirtual(claimsType, "get", MethodType.methodType(claimType, Identifier.class, int.class, int.class));
            owner = lookup.findVirtual(claimType, "getPlayerId", MethodType.methodType(UUID.class));
            protection = lookup.findVirtual(apiType, "getChunkProtection", MethodType.methodType(protectionType));
            isProtected = lookup.findVirtual(protectionType, "onBlockInteraction", MethodType.methodType(boolean.class, Entity.class,
                    InteractionHand.class, ItemStack.class, ServerLevel.class, BlockPos.class, Direction.class, boolean.class, boolean.class));
            access = lookup.findVirtual(protectionType, "hasChunkAccess", MethodType.methodType(boolean.class, UUID.class,
                    Identifier.class, int.class, int.class));
            api = lookup.findStatic(apiType, "get", MethodType.methodType(apiType, MinecraftServer.class));
        } catch (ReflectiveOperationException e) {
            PackFixes.LOGGER.warn("Pack fix mystical_claims does not fit this version of Open Parties and Claims, the Harvester "
                    + "does not ask it: {}", e.toString());
        }
        API = api;
        CLAIMS = claims;
        CLAIM = claim;
        OWNER = owner;
        PROTECTION = protection;
        PROTECTED = isProtected;
        ACCESS = access;
    }

    private OpenClaims() {
    }

    private static Class<?> find(String name) throws ClassNotFoundException {
        return Class.forName("xaero.pac.common." + name, false, OpenClaims.class.getClassLoader());
    }

    /** Who claimed the chunk of this block; null if nobody did. */
    static UUID owner(ServerLevel level, BlockPos pos) {
        if (API == null) return null;
        try {
            Object claim = CLAIM.invoke(CLAIMS.invoke(API.invoke(level.getServer())), level.dimension().identifier(),
                    pos.getX() >> 4, pos.getZ() >> 4);
            return claim == null ? null : (UUID) OWNER.invoke(claim);
        } catch (Throwable e) {
            throw passOn(e);
        }
    }

    /** Whether this player may change a block, without a message on the screen if not. */
    static boolean mayChange(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (API == null) return Claims.mayChange(level, player.getUUID(), player.getGameProfile().name(), pos);
        try {
            return !(boolean) PROTECTED.invoke(PROTECTION.invoke(API.invoke(level.getServer())), player, InteractionHand.MAIN_HAND,
                    player.getMainHandItem(), level, pos, Direction.UP, true, false);
        } catch (Throwable e) {
            throw passOn(e);
        }
    }

    /** Whether the player with this id, who may be offline, has full access to the claim around this block. */
    static boolean hasAccess(ServerLevel level, UUID player, BlockPos pos) {
        if (API == null) return true;
        try {
            return (boolean) ACCESS.invoke(PROTECTION.invoke(API.invoke(level.getServer())), player, level.dimension().identifier(),
                    pos.getX() >> 4, pos.getZ() >> 4);
        } catch (Throwable e) {
            throw passOn(e);
        }
    }

    private static RuntimeException passOn(Throwable e) {
        if (e instanceof Error error) throw error;
        return e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
    }
}
