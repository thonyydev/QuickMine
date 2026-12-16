package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class QuickMineScanner {

    public static List<BlockPos> findConnectedBlocks(
            Level level,
            BlockPos startPos,
            Predicate<BlockState> matcher,
            int maxBlocks) {
        return findConnectedBlocks(level, startPos, matcher, maxBlocks, pos -> true, () -> true);
    }

    /** One traversal for both mining and the preview; callers add their own eligibility and stop rules. */
    public static List<BlockPos> findConnectedBlocks(
            Level level, BlockPos startPos, Predicate<BlockState> matcher, int maxBlocks,
            Predicate<BlockPos> canProcess, BooleanSupplier canContinue) {
        if (maxBlocks <= 0) {
            return List.of();
        }
        return scan(startPos, maxBlocks,
                pos -> isMatchingBlock(level, pos, matcher) && canProcess.test(pos), canContinue);
    }

    static List<BlockPos> scan(BlockPos startPos, int maxBlocks,
                               Predicate<BlockPos> canProcess, BooleanSupplier canContinue) {
        if (maxBlocks <= 0) {
            return List.of();
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        Set<Long> visited = new HashSet<>(maxBlocks * 2);

        List<BlockPos> connectedBlocks = new ArrayList<>(maxBlocks);

        queue.add(startPos);
        visited.add(startPos.asLong());

        while (!queue.isEmpty()
                && connectedBlocks.size() < maxBlocks && canContinue.getAsBoolean()) {
            BlockPos pos = queue.pollFirst();

            if (!canProcess.test(pos)) {
                continue;
            }

            connectedBlocks.add(pos);

            enqueueNeighbors(
                    pos,
                    queue, visited);
        }

        return connectedBlocks;
    }

    static boolean isMatchingBlock(
            Level level,
            BlockPos pos,
            Predicate<BlockState> matcher) {
        if (!level.isLoaded(pos)) {
            return false;
        }

        BlockState state = level.getBlockState(pos);

        return !state.isAir() && matcher.test(state);
    }

    /**
     * Natural leaves that hang from the given logs. Leaves remember their distance to the nearest log,
     * so the search only walks outward (strictly increasing distance) and stops halfway to a neighbouring
     * tree instead of stripping its canopy. Player-placed (persistent) leaves are never included.
     */
    public static List<BlockPos> findTreeLeaves(Level level, Collection<BlockPos> logs, int maxLeaves) {
        return walkLeaves(logs, maxLeaves, pos -> leafDistance(level, pos));
    }

    /** @param leafDistance distance to the nearest log for natural leaves, 0 for anything else */
    static List<BlockPos> walkLeaves(Collection<BlockPos> logs, int maxLeaves, ToIntFunction<BlockPos> leafDistance) {
        List<BlockPos> leaves = new ArrayList<>();
        if (maxLeaves <= 0 || logs.isEmpty()) {
            return leaves;
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        for (BlockPos log : logs) {
            visited.add(log.asLong());
        }
        for (BlockPos log : logs) {
            for (Direction direction : Direction.values()) {
                BlockPos next = log.relative(direction);
                if (leafDistance.applyAsInt(next) > 0 && visited.add(next.asLong())) {
                    queue.addLast(next);
                }
            }
        }
        while (!queue.isEmpty() && leaves.size() < maxLeaves) {
            BlockPos pos = queue.pollFirst();
            leaves.add(pos);
            int distance = leafDistance.applyAsInt(pos);
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (leafDistance.applyAsInt(next) > distance && visited.add(next.asLong())) {
                    queue.addLast(next);
                }
            }
        }
        return leaves;
    }

    /** Distance to the nearest log for natural leaves; 0 for anything else. */
    private static int leafDistance(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return 0;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.LEAVES)
                || !state.hasProperty(BlockStateProperties.DISTANCE)
                || !state.hasProperty(BlockStateProperties.PERSISTENT)
                || state.getValue(BlockStateProperties.PERSISTENT)) {
            return 0;
        }
        return state.getValue(BlockStateProperties.DISTANCE);
    }

    /** Read-only checks the player would fail anyway; keeps the vein from spreading past protected blocks. */
    public static boolean canAttemptBreak(Player player, Level level, BlockPos pos, GameType mode) {
        BlockState state = level.getBlockState(pos);
        return (player.getAbilities().instabuild || state.getDestroySpeed(level, pos) >= 0)
                && !player.blockActionRestricted(level, pos, mode)
                && level.mayInteract(player, pos) // spawn protection and world border; destroyBlock skips them
                && (!(state.getBlock() instanceof GameMasterBlock) || player.canUseGameMasterBlocks())
                && player.getMainHandItem().getItem().canAttackBlock(state, level, pos, player);
    }

    static void enqueueNeighbors(
            BlockPos pos,
            ArrayDeque<BlockPos> queue,
            Set<Long> visited) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {

                    if (x == 0 && y == 0 && z == 0) {
                        continue;
                    }

                    int distance = Math.abs(x)
                            + Math.abs(y)
                            + Math.abs(z);

                    /*
                     * 1 = lado direto
                     * 2 = diagonal por aresta
                     * 3 = canto 3D
                     *
                     * QuickMine aceita lado direto
                     * e diagonal por aresta.
                     */
                    if (distance <= 2) {
                        BlockPos neighbor = pos.offset(x, y, z);
                        if (visited.add(neighbor.asLong())) {
                            queue.addLast(neighbor);
                        }
                    }
                }
            }
        }
    }

    private QuickMineScanner() {
    }
}
