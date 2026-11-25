package net.thonyy.quickmine.fabric;

import net.fabricmc.api.ModInitializer;
import net.thonyy.quickmine.QuickMine;

public final class QuickMineFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        QuickMine.init();
    }
}