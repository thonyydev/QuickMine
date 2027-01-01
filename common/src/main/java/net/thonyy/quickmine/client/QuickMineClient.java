package net.thonyy.quickmine.client;

public final class QuickMineClient {

    public static void init() {
        net.thonyy.quickmine.config.QuickMineClientConfig.load();
        KeyBindings.registerTickHandler();
        ReplantGuard.register();
        QuickMineHud.register();
    }

    private QuickMineClient() {
    }
}
