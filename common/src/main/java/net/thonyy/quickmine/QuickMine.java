package net.thonyy.quickmine;

import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.LifecycleEvent;

public final class QuickMine {

    public static final String MOD_ID = "quickmine";

    public static void init() {
        QuickMineConfig.load();

        QuickMineNetworking.register();
        QuickMineHandler.register();
        QuickMineCommands.register();
        PlayerEvent.PLAYER_JOIN.register(player -> QuickMineState.remove(player.getUUID()));
        PlayerEvent.PLAYER_QUIT.register(player -> QuickMineState.remove(player.getUUID()));
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, reason) -> QuickMineState.remove(player.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(server -> QuickMineState.clear());
    }

    private QuickMine() {
    }
}
