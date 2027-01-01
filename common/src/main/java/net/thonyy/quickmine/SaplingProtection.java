package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side: saplings QuickMine just replanted, which the player who felled the tree cannot break until their
 * client reports that the attack button was released. The client also blocks that click on its own
 * ({@code ReplantGuard}), so nothing is predicted wrong; this covers breaks already on the way and QuickMine's own.
 */
public final class SaplingProtection {

    private static final Map<UUID, Set<BlockPos>> PROTECTED = new ConcurrentHashMap<>();

    public static void protect(UUID playerId, Collection<BlockPos> saplings) {
        PROTECTED.computeIfAbsent(playerId, id -> ConcurrentHashMap.newKeySet()).addAll(saplings);
    }

    public static boolean isProtected(UUID playerId, BlockPos pos) {
        return covers(PROTECTED.getOrDefault(playerId, Set.of()), pos);
    }

    /** A sapling, or the ground holding it: breaking that would pop the sapling off. */
    public static boolean covers(Set<BlockPos> saplings, BlockPos pos) {
        return !saplings.isEmpty() && (saplings.contains(pos) || saplings.contains(pos.above()));
    }

    public static void release(UUID playerId) {
        PROTECTED.remove(playerId);
    }

    public static void clear() {
        PROTECTED.clear();
    }

    private SaplingProtection() {
    }
}
