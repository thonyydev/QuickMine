package net.thonyy.quickmine;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Which players have QuickMine active, and with which shape. */
public final class QuickMineState {

    private static final Map<UUID, MiningShape> ACTIVE_PLAYERS = new ConcurrentHashMap<>();

    public static void setActive(UUID playerId, boolean active, MiningShape shape) {
        if (active) {
            ACTIVE_PLAYERS.put(playerId, shape);
        } else {
            ACTIVE_PLAYERS.remove(playerId);
        }
    }

    public static boolean isActive(UUID playerId) {
        return ACTIVE_PLAYERS.containsKey(playerId);
    }

    public static MiningShape getShape(UUID playerId) {
        return ACTIVE_PLAYERS.getOrDefault(playerId, MiningShape.VEIN);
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
