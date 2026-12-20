package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MiningShapeTest {
    private static final BlockPos TARGET = new BlockPos(10, 64, 10);

    @Test void veinHasNoFixedPositions() {
        assertTrue(MiningShape.VEIN.positions(TARGET, Direction.NORTH, Direction.NORTH, 64).isEmpty());
    }

    @Test void tunnelDigsWholeSlicesAlongTheLookDirection() {
        List<BlockPos> tunnel = MiningShape.TUNNEL.positions(TARGET, Direction.NORTH, Direction.NORTH, 27);
        assertEquals(27, tunnel.size());
        assertEquals(TARGET, tunnel.getFirst());
        assertEquals(27, new HashSet<>(tunnel).size());
        for (BlockPos pos : tunnel) {
            assertTrue(Math.abs(pos.getX() - TARGET.getX()) <= 1);
            assertTrue(Math.abs(pos.getY() - TARGET.getY()) <= 1);
            // North is -Z: three slices, the target's and two further in.
            assertTrue(pos.getZ() <= TARGET.getZ() && pos.getZ() >= TARGET.getZ() - 2);
        }
    }

    @Test void lookingDownMakesAShaft() {
        List<BlockPos> shaft = MiningShape.TUNNEL.positions(TARGET, Direction.DOWN, Direction.NORTH, 18);
        assertTrue(shaft.stream().allMatch(pos -> pos.getY() == 64 || pos.getY() == 63));
        assertEquals(9, shaft.stream().filter(pos -> pos.getY() == 63).count());
    }

    @Test void tunnelStopsAtTheLimitWithTheCenterFirst() {
        List<BlockPos> tunnel = MiningShape.TUNNEL.positions(TARGET, Direction.EAST, Direction.EAST, 10);
        assertEquals(10, tunnel.size());
        // The tenth block starts the second slice with its center.
        assertEquals(TARGET.east(), tunnel.get(9));
    }

    @Test void staircaseGoesOneForwardAndOneDownPerStep() {
        List<BlockPos> stairs = MiningShape.STAIRS.positions(TARGET, Direction.NORTH, Direction.SOUTH, 9);
        assertEquals(List.of(
                TARGET, TARGET.above(), TARGET.above(2),
                TARGET.south().below(), TARGET.south(), TARGET.south().above(),
                TARGET.south(2).below(2), TARGET.south(2).below(), TARGET.south(2)), stairs);
    }

    @Test void staircaseUpGoesOneForwardAndOneUpPerStep() {
        List<BlockPos> stairs = MiningShape.STAIRS_UP.positions(TARGET, Direction.NORTH, Direction.SOUTH, 9);
        assertEquals(List.of(
                TARGET, TARGET.above(), TARGET.above(2),
                TARGET.south().above(), TARGET.south().above(2), TARGET.south().above(3),
                TARGET.south(2).above(2), TARGET.south(2).above(3), TARGET.south(2).above(4)), stairs);
        // The floor of each step is left in place.
        assertFalse(stairs.contains(TARGET.south()));
        assertFalse(stairs.contains(TARGET.south(2).above()));
    }

    @Test void shapesCycleInMenuOrder() {
        assertEquals(MiningShape.STAIRS_UP, MiningShape.STAIRS.cycle(1));
        assertEquals(MiningShape.LAYER, MiningShape.STAIRS_UP.cycle(1));
        assertEquals(MiningShape.STAIRS_UP, MiningShape.byName("stairs_up"));
        assertEquals("shape.quickmine.stairs_up", MiningShape.STAIRS_UP.translationKey());
    }

    @Test void layerIsTheLargestCenteredOddSquare() {
        List<BlockPos> layer = MiningShape.LAYER.positions(TARGET, Direction.DOWN, Direction.NORTH, 64);
        assertEquals(49, layer.size());
        assertEquals(TARGET, layer.getFirst());
        assertTrue(layer.stream().allMatch(pos -> pos.getY() == TARGET.getY()
                && Math.abs(pos.getX() - TARGET.getX()) <= 3 && Math.abs(pos.getZ() - TARGET.getZ()) <= 3));
        assertEquals(1, MiningShape.LAYER.positions(TARGET, Direction.DOWN, Direction.NORTH, 8).size());
    }

    @Test void cyclingWrapsAroundAndUnknownIdsFallBackToVein() {
        assertEquals(MiningShape.TUNNEL, MiningShape.VEIN.cycle(1));
        assertEquals(MiningShape.LAYER, MiningShape.VEIN.cycle(-1));
        assertEquals(MiningShape.VEIN, MiningShape.LAYER.cycle(1));
        assertEquals(MiningShape.VEIN, MiningShape.byId(99));
        assertEquals(MiningShape.STAIRS, MiningShape.byName("stairs"));
        assertEquals(MiningShape.VEIN, MiningShape.byName("unknown"));
    }
}
