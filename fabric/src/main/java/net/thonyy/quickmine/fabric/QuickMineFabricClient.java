package net.thonyy.quickmine.fabric;

import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineClient;
import net.thonyy.quickmine.client.QuickMineOutlineRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class QuickMineFabricClient
        implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        KeyMappingRegistry.register(
                KeyBindings.QUICKMINE_KEY
        );

        QuickMineClient.init();
        KeyMappingRegistry.register(KeyBindings.CONFIG_KEY);
        WorldRenderEvents.START.register(context -> QuickMineOutlineRenderer.beginFrame());
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            QuickMineOutlineRenderer.render(context.matrixStack(), context.consumers(), context.camera(),
                    outline.blockPos(), context.translucentBlockOutline());
            return true;
        });
    }
}
