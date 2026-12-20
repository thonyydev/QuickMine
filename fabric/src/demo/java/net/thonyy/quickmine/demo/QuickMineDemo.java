package net.thonyy.quickmine.demo;

import net.fabricmc.api.ClientModInitializer;
import net.thonyy.quickmine.config.QuickMineConfig;

/** Dev-only entrypoint: only on the runDemo classpath, never in the release jar. */
public final class QuickMineDemo implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (System.getProperty("quickmine.demo.scenes") == null) {
            DemoDirector.LOGGER.warn("[demo] Not started with :fabric:runDemo, recorder disabled");
            return;
        }
        // The demo holds the key down, so it needs hold mode.
        QuickMineConfig.Settings settings = QuickMineConfig.snapshot();
        if (settings.toggleMode) {
            settings.toggleMode = false;
            QuickMineConfig.save(settings);
        }
        try {
            DemoDirector.init();
        } catch (Exception e) {
            throw new IllegalStateException("Could not start the QuickMine demo recorder", e);
        }
    }
}
