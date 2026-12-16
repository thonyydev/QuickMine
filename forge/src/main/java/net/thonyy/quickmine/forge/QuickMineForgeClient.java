package net.thonyy.quickmine.forge;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.thonyy.quickmine.client.KeyBindings;
import net.thonyy.quickmine.client.QuickMineClient;
import net.thonyy.quickmine.client.QuickMineConfigScreen;
import net.thonyy.quickmine.client.QuickMineOutlineRenderer;

public final class QuickMineForgeClient {

    public static void register(IEventBus modEventBus) {
        // Keep Screen references out of the entrypoint loaded on dedicated servers.
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new QuickMineConfigScreen(parent)));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase == TickEvent.Phase.START) {
                QuickMineOutlineRenderer.beginFrame();
            }
        });
        MinecraftForge.EVENT_BUS.addListener(QuickMineForgeClient::renderOutline);
        modEventBus.addListener(QuickMineForgeClient::registerKeyMappings);
        modEventBus.addListener(QuickMineForgeClient::clientSetup);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KeyBindings.QUICKMINE_KEY);
        event.register(KeyBindings.CONFIG_KEY);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(QuickMineClient::init);
    }

    private static void renderOutline(RenderHighlightEvent.Block event) {
        QuickMineOutlineRenderer.render(event.getPoseStack(), event.getMultiBufferSource(), event.getCamera(),
                event.getTarget().getBlockPos());
    }

    private QuickMineForgeClient() {
    }
}
