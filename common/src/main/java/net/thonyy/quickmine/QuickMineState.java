package net.thonyy.quickmine;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class QuickMineState {

    private static final Set<UUID> ACTIVE_PLAYERS =
            ConcurrentHashMap.newKeySet();

    public static void setActive(UUID playerId, boolean active) {
        if (active) {
            ACTIVE_PLAYERS.add(playerId);
        } else {
            ACTIVE_PLAYERS.remove(playerId);
        }
    }

    public static boolean isActive(UUID playerId) {
        return ACTIVE_PLAYERS.contains(playerId);
    }

    public static void remove(UUID playerId) {
        ACTIVE_PLAYERS.remove(playerId);
    }

    public static void clear() {
        ACTIVE_PLAYERS.clear();
    }

    private QuickMineState() {
    }
}
