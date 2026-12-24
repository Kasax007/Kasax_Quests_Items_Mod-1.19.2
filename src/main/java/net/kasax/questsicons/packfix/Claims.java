package net.kasax.questsicons.packfix;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Asks the claim mods whether somebody may change a block: with Fabric's block break event for a fake player with that id. */
final class Claims {
    private Claims() {
    }

    /** The question comes from a fake player, so a "no" puts no message on anybody's screen. */
    static boolean mayChange(ServerLevel level, UUID who, String name, BlockPos pos) {
        ServerPlayer asking = FakePlayer.get(level, new GameProfile(who, name));
        return level.mayInteract(asking, pos) && PlayerBlockBreakEvents.BEFORE.invoker()
                .beforeBlockBreak(level, asking, pos, level.getBlockState(pos), level.getBlockEntity(pos));
    }
}
