package net.thonyy.quickmine.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.thonyy.quickmine.QuickMine;

@Mod(QuickMine.MOD_ID)
public final class QuickMineNeoForge {

    public QuickMineNeoForge(
            IEventBus modEventBus,
            ModContainer modContainer,
            Dist dist
    ) {
        QuickMine.init();

        if (dist == Dist.CLIENT) {
            QuickMineNeoForgeClient.register(
                    modEventBus,
                    modContainer
            );
        }
    }
}
