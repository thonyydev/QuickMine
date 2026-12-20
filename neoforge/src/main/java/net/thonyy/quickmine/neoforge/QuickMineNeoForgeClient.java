package net.thonyy.quickmine.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineClient;
import net.thonyy.quickmine.client.QuickMineConfigScreen;
import net.thonyy.quickmine.client.QuickMineOutlineRenderer;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.CustomBlockOutlineRenderer;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

public final class QuickMineNeoForgeClient {

    // NeoForge calls custom outline renderers in both render passes; the shared renderer only draws in the
    // pass that matches the target block. Returning false keeps the vanilla outline of the target itself.
    private static final CustomBlockOutlineRenderer OUTLINE = (outline, buffers, poses, translucentPass, level) -> {
        QuickMineOutlineRenderer.render(poses, buffers, Minecraft.getInstance().gameRenderer.getMainCamera(),
                outline.pos(), translucentPass);
        return false;
    };

    public static void register(IEventBus modEventBus, ModContainer modContainer) {
        // Keep Screen references out of the entrypoint loaded on dedicated servers.
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (minecraft, parent) -> new QuickMineConfigScreen(parent)
        );
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> QuickMineOutlineRenderer.beginFrame());
        NeoForge.EVENT_BUS.addListener(QuickMineNeoForgeClient::renderOutline);
        modEventBus.addListener(
                QuickMineNeoForgeClient::registerKeyMappings
        );

        modEventBus.addListener(
                QuickMineNeoForgeClient::clientSetup
        );
    }

    private static void registerKeyMappings(
            RegisterKeyMappingsEvent event
    ) {
        event.registerCategory(KeyBindings.CATEGORY);
        event.register(
                KeyBindings.QUICKMINE_KEY
        );
        event.register(KeyBindings.CONFIG_KEY);
        event.register(KeyBindings.SHAPE_KEY);
    }

    private static void clientSetup(
            FMLClientSetupEvent event
    ) {
        event.enqueueWork(
                QuickMineClient::init
        );
    }

    private static void renderOutline(ExtractBlockOutlineRenderStateEvent event) {
        event.addCustomRenderer(OUTLINE);
    }

    private QuickMineNeoForgeClient() {
    }
}
