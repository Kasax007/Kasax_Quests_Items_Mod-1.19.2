package net.kasax.questsicons.compat;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.loader.api.FabricLoader;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.server.PackOptions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Pack option {@code "upgraded_iron_chests_tidy": "off_by_default"} (see {@link PackOptions}).
 *
 * <p>The mod Upgraded Iron Chests (id {@code upgraded-iron-chests}) keeps a setting "Keep stored items tidy" for every
 * player: while it is on, every chest the player opens or takes something out of moves its stacks together to the first
 * slots - vanilla chests too. The mod turns it on for every player in every world and has no file with which a pack could
 * change that. With the pack option Quest Icons switches the setting off once, the first time a player joins a world or
 * server. It is the player's own setting: whoever likes tidy chests switches it on again in the chest mod's settings, and
 * it stays on.
 *
 * <p>The chest mod is not a dependency. Its switch is called by reflection; if the mod is missing, nothing happens. If the
 * mod has changed and the switch cannot be used, nothing happens either, with one line in the log.
 */
public final class UpgradedIronChests {
    public static final String MOD_ID = "upgraded-iron-chests";

    /** True once the default was applied to this player in this world. From then on the player's own choice counts. */
    public static final AttachmentType<Boolean> TIDY_DEFAULT_APPLIED = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(QuestsIcons.MOD_ID, "uic_tidy_default_applied"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private static final String MAIN_CLASS = "in2bubble.upgradedironchests.In2bubble";
    /**
     * The chat line for a client that has no Quest Icons language file with this key (the same sentence as in
     * {@code en_us.json}; a test keeps the two in step). The chest mod shows its buttons below the normal inventory only,
     * not in the Creative inventory.
     */
    static final String HINT_FALLBACK = "Chests now leave your items where you put them. To have them tidied "
            + "automatically again, open your inventory (not in Creative mode), click the gear button below it and switch on "
            + "\"Keep stored items tidy\".";

    private static Method isTidyOn;
    private static Method setTidy;
    private static boolean unusable;

    private UpgradedIronChests() {
    }

    /** Registers the attachment type (it has to exist before a world is loaded). */
    public static void init() {
    }

    /** Called when a player joins: applies the pack's default once per player and world. */
    public static void onJoin(ServerPlayer player) {
        if (!PackOptions.get().ironChestsTidyOffByDefault() || unusable) return;
        if (Boolean.TRUE.equals(player.getAttached(TIDY_DEFAULT_APPLIED))) return;
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) return;
        try {
            if (setTidy == null) {
                Class<?> main = Class.forName(MAIN_CLASS);
                isTidyOn = main.getMethod("isAutoCompactionEnabled", net.minecraft.world.entity.player.Player.class);
                setTidy = main.getMethod("setPlayerAutoCompaction", ServerPlayer.class, boolean.class);
            }
            // A player the chest mod has never seen gets its default, which is "on": so "on" here does not tell a new
            // player from one who has played with tidy chests. The hint goes to players with playtime only.
            boolean wasOn = (Boolean) isTidyOn.invoke(null, player);
            if (wasOn) {
                setTidy.invoke(null, player, false);
                if ((Boolean) isTidyOn.invoke(null, player)) {
                    // The chest mod did not take the change. No marker and no hint: nothing was switched.
                    unusable = true;
                    QuestsIcons.LOGGER.warn("Pack option upgraded_iron_chests_tidy: the chest mod did not accept the change. "
                            + "'Keep stored items tidy' stays as the mod sets it.");
                    return;
                }
            }
            player.setAttached(TIDY_DEFAULT_APPLIED, true);
            if (wasOn) {
                QuestsIcons.LOGGER.info("Pack option {}: switched off 'Keep stored items tidy' once for {}", "upgraded_iron_chests_tidy", player.getGameProfile().name());
                if (hasPlayedBefore(player)) {
                    player.sendSystemMessage(Component.translatableWithFallback("questsicons.pack.iron_chests_tidy_off", HINT_FALLBACK)
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // Nothing may leave this method: an exception in a join listener ends the player's login.
            unusable = true;
            Throwable cause = e instanceof InvocationTargetException && e.getCause() != null ? e.getCause() : e;
            QuestsIcons.LOGGER.warn("Pack option upgraded_iron_chests_tidy: could not use the chest mod's switch. "
                    + "'Keep stored items tidy' stays as the mod sets it.", cause);
        }
    }

    /** More than a minute of playtime in this world: the player has seen how chests behaved before. */
    private static boolean hasPlayedBefore(ServerPlayer player) {
        return player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) > 20 * 60;
    }
}
