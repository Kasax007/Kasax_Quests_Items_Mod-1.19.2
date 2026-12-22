package net.kasax.questsicons.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.kasax.questsicons.QuestsIcons;
import net.kasax.questsicons.net.QuestNet;
import net.kasax.questsicons.packfix.PackFix;
import net.kasax.questsicons.packfix.PackFixes;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Client side of the pack fix {@code vein_miner_key}: a "Vein Miner" key in the Controls (default: the key left of the
 * 1, the usual one for vein mining). While it is held, breaking an ore takes the whole vein. The server decides, so it
 * is told about every press and release. The key only exists when the pack switched the fix on and has the vein miner.
 */
@Environment(EnvType.CLIENT)
public final class VeinMinerKeyClient {
    public static final String NAME = "key.questsicons.vein_miner";
    private static KeyMapping key;
    /** What the server was told last. */
    private static boolean told;

    private VeinMinerKeyClient() {
    }

    public static void init() {
        if (!PackFixes.isInForce(PackFix.VEIN_MINER_KEY)) return;
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(QuestsIcons.MOD_ID, "vein_miner"));
        key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(NAME, InputConstants.Type.KEYBOARD, InputConstants.KEY_GRAVE, category));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> told = false);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> told = false);
        // At the start of the tick: the server hears of the key before the block that breaks in the same tick.
        ClientTickEvents.START_CLIENT_TICK.register(VeinMinerKeyClient::tick);
    }

    private static void tick(Minecraft mc) {
        boolean down = mc.player != null && key.isDown();
        if (down == told || !ClientPlayNetworking.canSend(QuestNet.VeinKey.TYPE)) return;
        ClientPlayNetworking.send(new QuestNet.VeinKey(down));
        told = down;
    }
}
