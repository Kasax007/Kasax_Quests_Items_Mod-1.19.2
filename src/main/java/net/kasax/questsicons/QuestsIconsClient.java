package net.kasax.questsicons;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.kasax.questsicons.block.ModBlocks;
import net.kasax.questsicons.client.ClientQuests;
import net.kasax.questsicons.client.DefaultServerRunner;
import net.kasax.questsicons.client.KeyMigrationRunner;
import net.kasax.questsicons.client.render.DreamStarPedestalRenderer;

public class QuestsIconsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientQuests.init();
        // The pack's key migrations and default servers (pack_options.json), once options.txt is read.
        ClientLifecycleEvents.CLIENT_STARTED.register(KeyMigrationRunner::run);
        ClientLifecycleEvents.CLIENT_STARTED.register(DefaultServerRunner::run);
        BlockEntityRendererRegistry.register(ModBlocks.DREAM_STAR_PEDESTAL_BE, DreamStarPedestalRenderer::new);
    }
}
