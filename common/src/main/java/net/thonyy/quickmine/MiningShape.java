package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a QuickMine break covers. VEIN follows the ore; the others are fixed shapes around the target. */
public enum MiningShape {
    VEIN, TUNNEL, STAIRS, STAIRS_UP, LAYER;

    private static final MiningShape[] VALUES = values();

    public String translationKey() {
        return "shape.quickmine." + name().toLowerCase(Locale.ROOT);
    }

    public MiningShape cycle(int steps) {
        return VALUES[Math.floorMod(ordinal() + steps, VALUES.length)];
    }

    /** Unknown ids (another mod version) fall back to VEIN. */
    public static MiningShape byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : VEIN;
    }

    public static MiningShape byName(String name) {
        for (MiningShape shape : VALUES) {
            if (shape.name().equalsIgnoreCase(name)) {
                return shape;
            }
        }
        return VEIN;
    }

    /**
     * Positions of a fixed shape in mining order, starting with the target; empty for VEIN.
     * At most {@code max} positions, so a cut keeps whole tunnel slices and staircase steps first.
     *
     * @param look   direction the player looks along; tunnels go that way (down makes a shaft)
     * @param facing horizontal direction the player faces; staircases go that way (down or up)
     */
    public List<BlockPos> positions(BlockPos target, Direction look, Direction facing, int max) {
        List<BlockPos> positions = new ArrayList<>();
        if (max <= 0) {
            return positions;
        }
        switch (this) {
            case VEIN -> {
                return positions;
            }
            case TUNNEL -> {
                // A 3x3 slice across the look direction, then the next slice one block further in.
                Direction up = look.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
                Direction side = look.getAxis() == Direction.Axis.Y ? Direction.EAST : look.getClockWise();
                for (int depth = 0; positions.size() < max; depth++) {
                    BlockPos center = target.relative(look, depth);
                    positions.add(center);
                    for (int u = -1; u <= 1; u++) {
                        for (int v = -1; v <= 1; v++) {
                            if ((u != 0 || v != 0) && positions.size() < max) {
                                positions.add(center.relative(up, u).relative(side, v));
                            }
                        }
                    }
                }
            }
            case STAIRS, STAIRS_UP -> {
                // Each step is one block forward and one down (or up), three blocks tall so the player can
                // walk it. Going up, the block under each step stays as its floor.
                int rise = this == STAIRS_UP ? 1 : -1;
                for (int step = 0; positions.size() < max; step++) {
                    BlockPos base = target.relative(facing, step).above(rise * step);
                    for (int height = 0; height < 3 && positions.size() < max; height++) {
                        positions.add(base.above(height));
                    }
                }
            }
            case LAYER -> {
                // The largest odd square that fits, centered on the target, nearest rings first.
                int radius = 0;
                while ((2 * radius + 3) * (2 * radius + 3) <= max) {
                    radius++;
                }
                for (int ring = 0; ring <= radius; ring++) {
                    for (int x = -ring; x <= ring; x++) {
                        for (int z = -ring; z <= ring; z++) {
                            if (Math.max(Math.abs(x), Math.abs(z)) == ring) {
                                positions.add(target.offset(x, 0, z));
                            }
                        }
                    }
                }
            }
        }
        return positions;
    }
}
