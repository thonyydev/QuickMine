package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class QuickMineScannerTest {
    @Test void adjacencyKeepsFacesAndEdgesButExcludesCorners() {
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<Long>();
        visited.add(BlockPos.ZERO.asLong());
        QuickMineScanner.enqueueNeighbors(BlockPos.ZERO, queue, visited);
        assertEquals(18, queue.size());
        assertTrue(queue.contains(new BlockPos(1, 0, 0)));
        assertTrue(queue.contains(new BlockPos(1, 1, 0)));
        assertFalse(queue.contains(new BlockPos(1, 1, 1)));
        assertFalse(queue.contains(BlockPos.ZERO));
    }

    @Test void overlappingFrontiersNeverQueueTheSamePositionTwice() {
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<Long>();
        visited.add(BlockPos.ZERO.asLong());
        QuickMineScanner.enqueueNeighbors(BlockPos.ZERO, queue, visited);
        QuickMineScanner.enqueueNeighbors(new BlockPos(1, 0, 0), queue, visited);
        int size = queue.size();
        QuickMineScanner.enqueueNeighbors(BlockPos.ZERO, queue, visited);
        assertEquals(size, queue.size());
        assertEquals(queue.size(), new HashSet<>(queue).size());
        assertFalse(queue.contains(BlockPos.ZERO));
    }

    @Test void leafWalkStopsHalfwayToTheNeighbouringTree() {
        // Our log at x=0, neighbour's log at x=4; leaves between them store the distance to the nearest log.
        var distances = java.util.Map.of(new BlockPos(1, 0, 0), 1, new BlockPos(2, 0, 0), 2,
                new BlockPos(3, 0, 0), 1, new BlockPos(0, 1, 0), 1, new BlockPos(0, 2, 0), 2);
        var found = QuickMineScanner.walkLeaves(List.of(BlockPos.ZERO), 512, pos -> distances.getOrDefault(pos, 0));
        assertEquals(Set.of(new BlockPos(1, 0, 0), new BlockPos(2, 0, 0), new BlockPos(0, 1, 0), new BlockPos(0, 2, 0)),
                new HashSet<>(found));
        assertEquals(2, QuickMineScanner.walkLeaves(List.of(BlockPos.ZERO), 2, pos -> distances.getOrDefault(pos, 0)).size());
    }

    @Test void zeroLimitDoesNotAccessTheWorld() {
        assertTrue(QuickMineScanner.findConnectedBlocks(null, BlockPos.ZERO, null, 0).isEmpty());
    }

    @Test void previewKeepsBreadthFirstOrderAndCountsOnlyAcceptedBlocks() {
        var left = new BlockPos(-1, 0, 0);
        var right = new BlockPos(1, 0, 0);
        Set<BlockPos> vein = Set.of(BlockPos.ZERO, left, right, new BlockPos(-2, 0, 0));
        assertEquals(List.of(BlockPos.ZERO, left, right),
                QuickMineScanner.scan(BlockPos.ZERO, 3, vein::contains, () -> true));
    }

    @Test void previewCannotTraverseRejectedBlocksOrThreeDimensionalCorners() {
        Set<BlockPos> disconnected = Set.of(BlockPos.ZERO,
                new BlockPos(2, 0, 0), new BlockPos(1, 1, 1));
        assertEquals(List.of(BlockPos.ZERO),
                QuickMineScanner.scan(BlockPos.ZERO, 256, disconnected::contains, () -> true));
        assertTrue(QuickMineScanner.scan(BlockPos.ZERO, 256, pos -> false, () -> true).isEmpty());
    }

    @Test void previewStopRulePreventsFurtherProcessing() {
        var remaining = new AtomicInteger(2);
        var processed = new HashSet<BlockPos>();
        var found = QuickMineScanner.scan(BlockPos.ZERO, 256, pos -> {
            assertTrue(processed.add(pos));
            remaining.decrementAndGet();
            return true;
        }, () -> remaining.get() > 0);
        assertEquals(2, found.size());
        assertEquals(0, remaining.get());
        assertTrue(QuickMineScanner.scan(BlockPos.ZERO, 256, pos -> {
            fail("An exhausted tool must not process a block");
            return true;
        }, () -> false).isEmpty());
    }

    @Test void previewIncludesNeighborsOnEveryFaceAndEdgeWithoutDuplicates() {
        var vein = new HashSet<BlockPos>();
        vein.add(BlockPos.ZERO);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) + Math.abs(y) + Math.abs(z) <= 2) {
                        vein.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        var found = QuickMineScanner.scan(BlockPos.ZERO, 256, vein::contains, () -> true);
        assertEquals(19, found.size());
        assertEquals(vein, new HashSet<>(found));
    }
}
