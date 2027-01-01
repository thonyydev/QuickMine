package net.thonyy.quickmine;

import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.server.level.ServerPlayer;

public final class QuickMine {

    public static final String MOD_ID = "quickmine";

    public static void init() {
        QuickMineConfig.load();

        QuickMineNetworking.register();
        QuickMineHandler.register();
        QuickMineCommands.register();
        PlayerEvent.PLAYER_JOIN.register(QuickMine::forget);
        PlayerEvent.PLAYER_QUIT.register(QuickMine::forget);
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, reason) -> forget(player));
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> SaplingProtection.release(player.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            QuickMineState.clear();
            SaplingProtection.clear();
        });
    }

    private static void forget(ServerPlayer player) {
        QuickMineState.remove(player.getUUID());
        SaplingProtection.release(player.getUUID());
    }

    private QuickMine() {
    }
}
