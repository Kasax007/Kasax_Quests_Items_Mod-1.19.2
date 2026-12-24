package net.kasax.questsicons.packfix;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Pack fix {@code rftools_claims}: before an RFTools machine places a block (or an absorber takes one), the claim mods are
 * asked whether the machine's owner may change that block, the same way RFTools itself asks before its Builder digs.
 */
public final class RftoolsClaims {
    /** Name and id RFTools gives the fake player of a machine without an owner or with an owner who is offline. */
    private static final String NAME = "rftools_builder";
    private static final UUID NOBODY = UUID.nameUUIDFromBytes(NAME.getBytes(StandardCharsets.UTF_8));

    private RftoolsClaims() {
    }

    /** Whether the owner of the machine may change the block at {@code pos}; always true on the client. */
    public static boolean mayChange(Object machine, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) return true;
        UUID owner = owner(machine);
        ServerPlayer online = serverLevel.getServer().getPlayerList().getPlayer(owner);
        boolean may = Claims.mayChange(serverLevel, owner, online == null ? NAME : online.getGameProfile().name(), pos);
        if (!may) PackFixLog.rftoolsClaimed(machine instanceof BlockEntity be ? be.getBlockPos() : null, pos);
        return may;
    }

    /** The owner RFTools noted when the machine was placed ({@code GenericTileEntity.getOwnerUUID}), or nobody. */
    static UUID owner(Object machine) {
        try {
            if (machine.getClass().getMethod("getOwnerUUID").invoke(machine) instanceof UUID owner) return owner;
        } catch (NoSuchMethodException | IllegalAccessException e) {
            PackFixLog.rftoolsOwnerUnknown(e);
        } catch (InvocationTargetException e) {
            PackFixLog.rftoolsOwnerUnknown(e.getCause());
        }
        return NOBODY;
    }

    /** The id of a machine without an owner (for tests). */
    static UUID nobody() {
        return NOBODY;
    }
}
