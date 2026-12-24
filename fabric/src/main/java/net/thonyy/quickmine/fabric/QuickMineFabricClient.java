package net.thonyy.quickmine.fabric;

import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineClient;
import net.thonyy.quickmine.client.QuickMineOutlineRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;

public final class QuickMineFabricClient
        implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        KeyMapping.Category.register(KeyBindings.CATEGORY.id());
        KeyMappingRegistry.register(
                KeyBindings.QUICKMINE_KEY
        );

        QuickMineClient.init();
        KeyMappingRegistry.register(KeyBindings.CONFIG_KEY);
        KeyMappingRegistry.register(KeyBindings.SHAPE_KEY);
        LevelRenderEvents.START_MAIN.register(context -> QuickMineOutlineRenderer.beginFrame());
        // Fires once per frame, in the render pass (solid or translucent) that draws the target's outline.
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> {
            QuickMineOutlineRenderer.render(context.poseStack(), context.bufferSource(),
                    Minecraft.getInstance().gameRenderer.getMainCamera(), outline.pos(), outline.isTranslucent());
            return true;
        });
    }
}
