package net.thonyy.quickmine.client;

public final class QuickMineClient {

    public static void init() {
        net.thonyy.quickmine.config.QuickMineClientConfig.load();
        KeyBindings.registerTickHandler();
        QuickMineHud.register();
    }

    private QuickMineClient() {
    }
}
