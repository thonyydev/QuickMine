package net.thonyy.quickmine.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineClient;
import net.thonyy.quickmine.client.QuickMineConfigScreen;
import net.thonyy.quickmine.client.QuickMineOutlineRenderer;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

public final class QuickMineNeoForgeClient {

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
        event.register(
                KeyBindings.QUICKMINE_KEY
        );
        event.register(KeyBindings.CONFIG_KEY);
    }

    private static void clientSetup(
            FMLClientSetupEvent event
    ) {
        event.enqueueWork(
                QuickMineClient::init
        );
    }

    private static void renderOutline(RenderHighlightEvent.Block event) {
        QuickMineOutlineRenderer.render(event.getPoseStack(), event.getMultiBufferSource(), event.getCamera(),
                event.getTarget().getBlockPos(), event.isForTranslucentBlocks());
    }

    private QuickMineNeoForgeClient() {
    }
}
