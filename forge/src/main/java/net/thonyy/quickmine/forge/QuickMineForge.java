package net.thonyy.quickmine.forge;

import dev.architectury.platform.forge.EventBuses;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.thonyy.quickmine.QuickMine;

@Mod(QuickMine.MOD_ID)
public final class QuickMineForge {

    public QuickMineForge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        // Architectury on Forge needs the mod bus before any of its events are used.
        EventBuses.registerModEventBus(QuickMine.MOD_ID, modEventBus);
        QuickMine.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            QuickMineForgeClient.register(modEventBus);
        }
    }
}
